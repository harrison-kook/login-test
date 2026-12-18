package kr.co.tororang.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;

/**
 * KAKAO_CLIENT_ID 가 비면 카카오 로그인만 꺼진다. 앱은 뜨고, 로그인 시작 주소로 오면 /login?error=PROVIDER_DISABLED
 * (결정 20261218-auth-oauth-flow). 콜백 주소로 와도 같다. 공백만 있는 값은 SocialClientRegistrationsTest 에서 본다.
 */
@SpringBootTest(properties = { "KAKAO_CLIENT_ID=", "KAKAO_CLIENT_SECRET=" })
@AutoConfigureMockMvc
class KakaoDisabledTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 키가_없어도_앱은_뜨고_서버_상태는_UP() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void 키가_없으면_카카오_로그인_시작은_로그인_화면으로_PROVIDER_DISABLED() throws Exception {
        mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_DISABLED));
    }

    @Test
    void 키가_없으면_카카오_콜백도_로그인_화면으로_PROVIDER_DISABLED() throws Exception {
        mockMvc.perform(get("/api/auth/oauth2/callback/kakao")
                .param("code", "fake-code-disabled")
                .param("state", "fake-state-disabled"))
                .andExpect(LoginRedirects.redirectsToLoginError(SocialLoginErrorCode.PROVIDER_DISABLED));
    }

    @Test
    void 키가_없어도_미로그인_내_정보는_401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }
}
