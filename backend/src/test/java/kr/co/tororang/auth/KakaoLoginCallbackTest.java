package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.SocketTimeoutException;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.ResourceAccessException;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;
import kr.co.tororang.support.TestKakao;

/**
 * AU1.2 카카오 로그인 콜백의 성공·실패(결정 20261218-auth-oauth-flow, 20261218-auth-session,
 * 20261218-auth-screens-errors, 20261218-auth-scope-member).
 * 공급자 경계(code→토큰 SocialAccessTokenResponseClient, 사용자 정보 조회 SocialUserInfoClient)는 테스트 더블이다.
 * 실제 공급자·네트워크에 붙지 않는다. 공급자 사용자 ID 는 이 클래스 전용(93xxxx)으로 고정한다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class KakaoLoginCallbackTest extends IntegrationTestSupport {

    private static final String START = "/api/auth/oauth2/authorization/kakao";
    private static final String CALLBACK = "/api/auth/oauth2/callback/kakao";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SocialAccessTokenResponseClient tokenClient;

    @MockitoBean
    SocialUserInfoClient userInfoClient;

    private void providerGivesToken() {
        when(tokenClient.getTokenResponse(any())).thenReturn(
                OAuth2AccessTokenResponse.withToken(TestKakao.ACCESS_TOKEN_VALUE)
                        .tokenType(OAuth2AccessToken.TokenType.BEARER)
                        .expiresIn(3600)
                        .build());
    }

    private void providerGivesUser(long kakaoId, String nickname, String email) {
        when(userInfoClient.loadUser(any())).thenReturn(
                TestKakao.providerUser(TestKakao.attributes(kakaoId, nickname, email)));
    }

    /** 로그인 시작 → 콜백(code, 받은 state). 시작에 쓸 세션을 주지 않으면 새 세션. */
    private ResultActions loginThroughCallback(MockHttpSession session, String code) throws Exception {
        var startRequest = get(START);
        if (session != null) {
            startRequest.session(session);
        }
        MvcResult started = mockMvc.perform(startRequest).andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession startedSession = (MockHttpSession) started.getRequest().getSession(false);
        String state = LoginRedirects.queryParams(started.getResponse().getHeader("Location")).get("state");
        return mockMvc.perform(get(CALLBACK).session(startedSession).param("code", code).param("state", state));
    }

    private static MockHttpSession sessionOf(ResultActions actions) {
        return (MockHttpSession) actions.andReturn().getRequest().getSession(false);
    }

    // 정상: 로그인 성공
    @Test
    void 로그인에_성공하면_홈으로_이동한다() throws Exception {
        providerGivesToken();
        providerGivesUser(930001L, "성공회원", "ok-930001@example.com");

        loginThroughCallback(null, "fake-code-930001")
                .andExpect(LoginRedirects.redirectsToHome());
    }

    @Test
    void 로그인에_성공하면_세션이_생겨_내_정보를_볼_수_있다() throws Exception {
        providerGivesToken();
        providerGivesUser(930002L, "세션회원", null);

        ResultActions callback = loginThroughCallback(null, "fake-code-930002")
                .andExpect(LoginRedirects.redirectsToHome());

        mockMvc.perform(get("/api/me").session(sessionOf(callback)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("세션회원"));
    }

    // 경계: 세션 고정 방지
    @Test
    void 로그인하면_로그인_전과_다른_세션_ID_를_쓴다() throws Exception {
        providerGivesToken();
        providerGivesUser(930003L, "세션고정", null);
        MockHttpSession before = new MockHttpSession();
        String beforeId = before.getId();

        ResultActions callback = loginThroughCallback(before, "fake-code-930003")
                .andExpect(LoginRedirects.redirectsToHome());

        assertThat(sessionOf(callback).getId()).isNotEqualTo(beforeId);
    }

    @Test
    void 이미_로그인한_상태에서_다시_로그인하면_세션_ID_가_바뀌고_새_로그인_결과로_바뀐다() throws Exception {
        providerGivesToken();
        providerGivesUser(930004L, "첫번째회원", null);
        MockHttpSession session = sessionOf(loginThroughCallback(null, "fake-code-930004")
                .andExpect(LoginRedirects.redirectsToHome()));
        String firstLoginId = session.getId();
        mockMvc.perform(get("/api/me").session(session))
                .andExpect(jsonPath("$.nickname").value("첫번째회원"));

        providerGivesUser(930005L, "두번째회원", null);
        MockHttpSession again = sessionOf(loginThroughCallback(session, "fake-code-930005")
                .andExpect(LoginRedirects.redirectsToHome()));

        assertThat(again.getId()).isNotEqualTo(firstLoginId);
        mockMvc.perform(get("/api/me").session(again))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("두번째회원"));
    }

    // 경계: 성공 뒤 이동은 늘 / (결정 20261218-auth-login-hardening)
    @Test
    void 로그인_전에_내_정보를_불러_401_을_받은_세션이어도_성공하면_홈으로_이동한다() throws Exception {
        providerGivesToken();
        providerGivesUser(930010L, "저장요청무시", null);
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());

        loginThroughCallback(session, "fake-code-930010")
                .andExpect(LoginRedirects.redirectsToHome());
    }

    @Test
    void 로그인_시작에_다른_이동_주소를_붙여도_성공하면_홈으로_이동한다() throws Exception {
        providerGivesToken();
        providerGivesUser(930011L, "열린이동없음", null);
        MvcResult started = mockMvc.perform(get(START)
                .param("redirect", "https://evil.example")
                .param("continue", "https://evil.example/steal"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) started.getRequest().getSession(false);
        String state = LoginRedirects.queryParams(started.getResponse().getHeader("Location")).get("state");

        mockMvc.perform(get(CALLBACK).session(session).param("code", "fake-code-930011").param("state", state))
                .andExpect(LoginRedirects.redirectsToHome());
    }

    // 경계: 요청 Host 와 다른 호스트로 보내지 않는다
    @Test
    void Host_헤더가_있어도_성공_이동_주소는_상대_경로이거나_같은_호스트() throws Exception {
        providerGivesToken();
        providerGivesUser(930012L, "호스트회원", null);
        MvcResult started = mockMvc.perform(get(START).header("Host", "localhost:5173"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) started.getRequest().getSession(false);
        String state = LoginRedirects.queryParams(started.getResponse().getHeader("Location")).get("state");

        MvcResult callback = mockMvc.perform(get(CALLBACK).header("Host", "localhost:5173").session(session)
                .param("code", "fake-code-930012").param("state", state))
                .andExpect(LoginRedirects.redirectsToHome())
                .andReturn();

        LoginRedirects.assertRelativeOrSameHost(callback.getResponse().getHeader("Location"), "localhost:5173");
    }

    @Test
    void Host_헤더가_있어도_실패_이동_주소는_상대_경로이거나_같은_호스트() throws Exception {
        when(tokenClient.getTokenResponse(any())).thenThrow(
                new OAuth2AuthorizationException(new OAuth2Error("invalid_token_response")));
        MvcResult started = mockMvc.perform(get(START).header("Host", "localhost:5173"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) started.getRequest().getSession(false);
        String state = LoginRedirects.queryParams(started.getResponse().getHeader("Location")).get("state");

        MvcResult callback = mockMvc.perform(get(CALLBACK).header("Host", "localhost:5173").session(session)
                .param("code", "fake-code-930013").param("state", state))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR))
                .andReturn();

        LoginRedirects.assertRelativeOrSameHost(callback.getResponse().getHeader("Location"), "localhost:5173");
    }

    // 오류: 공급자 토큰 교환 실패
    @Test
    void 토큰_교환이_실패하면_PROVIDER_ERROR_이고_로그인되지_않는다() throws Exception {
        when(tokenClient.getTokenResponse(any())).thenThrow(
                new OAuth2AuthorizationException(new OAuth2Error("invalid_token_response")));

        ResultActions callback = loginThroughCallback(null, "fake-code-930006")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    // 오류: 공급자 사용자 정보 조회 실패
    @Test
    void 사용자_정보_조회가_실패하면_PROVIDER_ERROR_이고_로그인되지_않는다() throws Exception {
        providerGivesToken();
        when(userInfoClient.loadUser(any())).thenThrow(
                new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info_response")));

        ResultActions callback = loginThroughCallback(null, "fake-code-930007")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    // 오류: 공급자 호출 시간 초과(결정 20261218-auth-provider-timeout). 경계 클라이언트가 시간 초과를
    // Spring 표준 오류(원인 SocketTimeoutException)로 바꿔 던지는 것을 테스트 더블로 흉내 낸다.
    @Test
    void 토큰_호출이_시간_초과되면_PROVIDER_ERROR_이고_로그인되지_않는다() throws Exception {
        when(tokenClient.getTokenResponse(any())).thenThrow(new OAuth2AuthorizationException(
                new OAuth2Error("invalid_token_response"),
                new ResourceAccessException("I/O error", new SocketTimeoutException("Read timed out"))));

        ResultActions callback = loginThroughCallback(null, "fake-code-930014")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    @Test
    void 사용자_정보_호출이_시간_초과되면_PROVIDER_ERROR_이고_로그인되지_않는다() throws Exception {
        providerGivesToken();
        when(userInfoClient.loadUser(any())).thenThrow(new OAuth2AuthenticationException(
                new OAuth2Error("invalid_user_info_response"),
                new ResourceAccessException("I/O error", new SocketTimeoutException("Read timed out"))));

        ResultActions callback = loginThroughCallback(null, "fake-code-930015")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    // 오류: 필수 항목(닉네임) 없음
    @Test
    void 닉네임을_받지_못하면_MISSING_REQUIRED_ATTRIBUTE_이고_로그인되지_않는다() throws Exception {
        providerGivesToken();
        providerGivesUser(930008L, null, "no-nick-930008@example.com");

        ResultActions callback = loginThroughCallback(null, "fake-code-930008")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    // 로그: provider 와 오류 코드만
    @Test
    void 닉네임_없음_실패_로그에는_이메일_공급자_사용자_ID_토큰_code_값이_없다(CapturedOutput output) throws Exception {
        providerGivesToken();
        providerGivesUser(930009L, null, "no-nick-930009@example.com");
        int before = output.getAll().length();

        loginThroughCallback(null, "fake-code-secret-930009")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        String log = output.getAll().substring(before);
        assertThat(log).contains("kakao").contains("MISSING_REQUIRED_ATTRIBUTE");
        for (String secret : Map.of(
                "email", "no-nick-930009@example.com",
                "providerUserId", "930009",
                "token", TestKakao.ACCESS_TOKEN_VALUE,
                "code", "fake-code-secret-930009").values()) {
            assertThat(log).doesNotContain(secret);
        }
    }
}
