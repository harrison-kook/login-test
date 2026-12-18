package kr.co.tororang.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;
import kr.co.tororang.support.TestKakao;

/**
 * 카카오 콜백의 재로그인·응답 경계(결정 20261218-auth-logout-relogin-fake).
 * 재로그인은 저장된 닉네임·이메일을 유지하고 닉네임이 없어도 성공, 닉네임 공백뿐인 첫 로그인은 MISSING, id 없음은 PROVIDER_ERROR.
 * 공급자 경계는 테스트 더블. 공급자 사용자 ID 는 이 클래스 전용(95xxxx).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class KakaoReloginCallbackTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SocialAccessTokenResponseClient tokenClient;

    @MockitoBean
    SocialUserInfoClient userInfoClient;

    private void providerGivesToken() {
        when(tokenClient.getTokenResponse(any())).thenReturn(
                OAuth2AccessTokenResponse.withToken(TestKakao.ACCESS_TOKEN_VALUE)
                        .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
    }

    private void providerGivesUser(long kakaoId, String nickname, String email) {
        when(userInfoClient.loadUser(any())).thenReturn(
                TestKakao.providerUser(TestKakao.attributes(kakaoId, nickname, email)));
    }

    private ResultActions login(String code) throws Exception {
        MvcResult started = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) started.getRequest().getSession(false);
        String state = LoginRedirects.queryParams(started.getResponse().getHeader("Location")).get("state");
        return mockMvc.perform(get("/api/auth/oauth2/callback/kakao").session(session)
                .param("code", code).param("state", state));
    }

    private static MockHttpSession sessionOf(ResultActions actions) {
        return (MockHttpSession) actions.andReturn().getRequest().getSession(false);
    }

    @Test
    void 다시_로그인할_때_닉네임이_없어도_로그인되고_내_정보는_저장된_닉네임() throws Exception {
        providerGivesToken();
        providerGivesUser(950001L, "저장된닉", null);
        login("fake-code-950001-a").andExpect(LoginRedirects.redirectsToHome());

        providerGivesUser(950001L, null, null);
        ResultActions again = login("fake-code-950001-b").andExpect(LoginRedirects.redirectsToHome());

        mockMvc.perform(get("/api/me").session(sessionOf(again)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("저장된닉"));
    }

    @Test
    void 다시_로그인할_때_공급자_값이_달라도_내_정보는_가입_때_닉네임_이메일() throws Exception {
        providerGivesToken();
        providerGivesUser(950002L, "가입닉", "join-950002@example.com");
        login("fake-code-950002-a").andExpect(LoginRedirects.redirectsToHome());

        providerGivesUser(950002L, "바뀐닉", "new-950002@example.com");
        ResultActions again = login("fake-code-950002-b").andExpect(LoginRedirects.redirectsToHome());

        mockMvc.perform(get("/api/me").session(sessionOf(again)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("가입닉"))
                .andExpect(jsonPath("$.email").value("join-950002@example.com"));
    }

    @Test
    void 첫_로그인인데_닉네임이_공백뿐이면_MISSING_REQUIRED_ATTRIBUTE() throws Exception {
        providerGivesToken();
        providerGivesUser(950003L, "   ", null);

        ResultActions callback = login("fake-code-950003")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }

    @Test
    void 첫_로그인_닉네임은_앞뒤_공백을_지운_값() throws Exception {
        providerGivesToken();
        providerGivesUser(950004L, "  다듬은닉  ", null);

        ResultActions callback = login("fake-code-950004").andExpect(LoginRedirects.redirectsToHome());

        mockMvc.perform(get("/api/me").session(sessionOf(callback)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("다듬은닉"))
                .andExpect(jsonPath("$.email").value(Matchers.nullValue()));
    }

    @Test
    void 카카오_응답에_id_가_없으면_PROVIDER_ERROR() throws Exception {
        providerGivesToken();
        Map<String, Object> attributes = TestKakao.attributes(950005L, "아이디없음", null);
        attributes.remove("id");
        attributes.put("connected_at", "2026-12-18T00:00:00Z");
        when(userInfoClient.loadUser(any())).thenReturn(new DefaultOAuth2User(List.of(), attributes, "connected_at"));

        ResultActions callback = login("fake-code-950005")
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_ERROR));

        mockMvc.perform(get("/api/me").session(sessionOf(callback))).andExpect(status().isUnauthorized());
    }
}
