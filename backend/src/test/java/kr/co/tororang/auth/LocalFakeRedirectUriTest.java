package kr.co.tororang.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;

/**
 * local-fake 가짜 인가 화면은 설정된 카카오 콜백 URI(기본값)가 아닌 redirect_uri 로는 보내지 않는다:
 * 400 이고 Location 이 없다(결정 20261218-auth-login-hardening).
 */
@SpringBootTest(properties = { "KAKAO_CLIENT_ID=", "KAKAO_CLIENT_SECRET=" })
@ActiveProfiles("local-fake")
@AutoConfigureMockMvc
class LocalFakeRedirectUriTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {
            "https://evil.example/api/auth/oauth2/callback/kakao",
            "http://localhost:5173/api/auth/oauth2/callback/naver",
            "http://localhost:5173/somewhere-else",
            // 호스트·포트만 다른 값: 설정값과 정확히 같은지 비교한다
            "http://127.0.0.1:5173/api/auth/oauth2/callback/kakao",
            "http://localhost:5174/api/auth/oauth2/callback/kakao",
    })
    void 설정된_콜백_URI_와_다른_redirect_uri_면_400_이고_이동하지_않는다(String redirectUri) throws Exception {
        mockMvc.perform(get("/api/fake-oauth/authorize")
                .param("redirect_uri", redirectUri)
                .param("state", "fake-state-redirect"))
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("Location"));
    }
}
