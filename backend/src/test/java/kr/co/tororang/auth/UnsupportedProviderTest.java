package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;

/**
 * 설정되지 않은 공급자(1차의 naver 포함, 모르는 이름)의 로그인 시작·콜백은 404 이고,
 * 스택·예외 메시지를 내보내지 않으며 로그인 화면으로 보내지 않는다(결정 20261218-auth-login-hardening).
 * 카카오 콜백에 error=access_denied 가 있어도 state 가 없으면 INVALID_STATE.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class UnsupportedProviderTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    private static void assertNotFoundWithoutLeak(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as("응답 상태").isEqualTo(404);
        assertThat(response.getHeader("Location")).as("이동 주소").isNull();
        String body = response.getContentAsString();
        assertThat(body).doesNotContain("Exception").doesNotContain("at kr.co.tororang").doesNotContain("구현 전");
    }

    @ParameterizedTest
    @ValueSource(strings = { "naver", "evil" })
    void 설정되지_않은_공급자의_로그인_시작은_404(String provider) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/oauth2/authorization/" + provider)).andReturn();

        assertNotFoundWithoutLeak(result.getResponse());
    }

    @ParameterizedTest
    @ValueSource(strings = { "naver", "evil" })
    void 설정되지_않은_공급자의_콜백은_404(String provider) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/oauth2/callback/" + provider)
                .param("code", "fake-code-unsupported")
                .param("state", "fake-state-unsupported"))
                .andReturn();

        assertNotFoundWithoutLeak(result.getResponse());
    }

    @Test
    void 카카오_콜백에_access_denied_가_있어도_state_가_없으면_INVALID_STATE() throws Exception {
        MvcResult started = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) started.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/oauth2/callback/kakao").session(session).param("error", "access_denied"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.INVALID_STATE));
    }
}
