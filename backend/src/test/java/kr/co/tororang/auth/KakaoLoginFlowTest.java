package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;
import kr.co.tororang.support.TestKakao;

/**
 * AU1.2 카카오 로그인 시작·콜백(결정 20261218-auth-oauth-flow, 20261218-auth-screens-errors).
 * 키(KAKAO_CLIENT_ID)가 있고 KAKAO_CLIENT_SECRET 은 비어 있다(선택 항목이라 로그인은 켜진다).
 * code 교환은 실제 공급자에 붙으므로 여기서는 하지 않는다. 공급자로 가기 전·공급자가 오류를 돌려준 경우만 HTTP 로 본다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class KakaoLoginFlowTest extends IntegrationTestSupport {

    private static final String START = "/api/auth/oauth2/authorization/kakao";
    private static final String CALLBACK = "/api/auth/oauth2/callback/kakao";

    @Autowired
    MockMvc mockMvc;

    private record Started(MockHttpSession session, String location, Map<String, String> params) {
    }

    private Started start() throws Exception {
        MvcResult result = mockMvc.perform(get(START))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        String location = result.getResponse().getHeader("Location");
        return new Started((MockHttpSession) result.getRequest().getSession(false), location,
                LoginRedirects.queryParams(location));
    }

    // 정상: 로그인 시작(미로그인으로 접근 가능)
    @Test
    void 로그인_시작은_미로그인도_카카오_인가_화면으로_보낸다() throws Exception {
        Started started = start();

        URI uri = URI.create(started.location());
        assertThat(uri.getScheme() + "://" + uri.getHost() + uri.getPath()).isEqualTo(TestKakao.AUTHORIZATION_URI);
        assertThat(started.params())
                .containsEntry("response_type", "code")
                .containsEntry("client_id", TestKakao.CLIENT_ID)
                .containsEntry("redirect_uri", TestKakao.DEFAULT_REDIRECT_URI);
        assertThat(started.params().get("state")).as("state").isNotBlank();
    }

    @Test
    void 로그인_시작마다_state_가_다르다() throws Exception {
        assertThat(start().params().get("state")).isNotEqualTo(start().params().get("state"));
    }

    // 오류: 사용자가 카카오 동의 화면에서 취소
    @Test
    void 카카오에서_취소하면_로그인_화면으로_ACCESS_DENIED() throws Exception {
        Started started = start();

        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("error", "access_denied")
                .param("state", started.params().get("state")))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.ACCESS_DENIED));
    }

    // 오류: state
    @Test
    void state_가_다르면_INVALID_STATE() throws Exception {
        Started started = start();

        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("code", "fake-code-1")
                .param("state", started.params().get("state") + "-tampered"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));
    }

    @Test
    void state_가_없으면_INVALID_STATE() throws Exception {
        Started started = start();

        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("code", "fake-code-2"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));
    }

    @Test
    void 로그인을_시작한_세션이_아니면_INVALID_STATE() throws Exception {
        Started started = start();

        mockMvc.perform(get(CALLBACK)
                .param("code", "fake-code-3")
                .param("state", started.params().get("state")))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));
    }

    // 경계: 이미 처리한 콜백을 다시 쓰면 인가 요청을 찾을 수 없다
    @Test
    void 이미_처리한_콜백을_다시_보내면_INVALID_STATE() throws Exception {
        Started started = start();
        String state = started.params().get("state");
        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("error", "access_denied")
                .param("state", state))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.ACCESS_DENIED));

        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("error", "access_denied")
                .param("state", state))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));
    }

    // 로그: provider 와 오류 코드만
    @Test
    void 로그인_실패_로그에는_provider_와_오류_코드만_남고_state_code_값은_없다(CapturedOutput output) throws Exception {
        Started started = start();
        String state = started.params().get("state");
        int before = output.getAll().length();

        mockMvc.perform(get(CALLBACK).session(started.session())
                .param("code", "fake-code-secret-4")
                .param("state", state + "-tampered"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));

        String log = output.getAll().substring(before);
        assertThat(log).contains("kakao").contains("INVALID_STATE");
        assertThat(log).doesNotContain(state).doesNotContain("fake-code-secret-4");
    }

    // 권한: 가짜 공급자 경로는 local-fake 프로필에만 있다
    @Test
    void local_fake_가_아니면_가짜_공급자_경로가_없다() throws Exception {
        mockMvc.perform(get("/api/fake-oauth/authorize")
                .param("redirect_uri", TestKakao.DEFAULT_REDIRECT_URI)
                .param("state", "fake-state-1"))
                .andExpect(status().is4xxClientError())
                .andExpect(header().doesNotExist("Location"));
    }
}
