package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;

/** 콜백 URI 는 환경변수 KAKAO_REDIRECT_URI 로 바꿀 수 있다(결정 20261218-auth-oauth-flow). */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY,
        "KAKAO_REDIRECT_URI=" + KakaoRedirectUriOverrideTest.OVERRIDDEN })
@AutoConfigureMockMvc
class KakaoRedirectUriOverrideTest extends IntegrationTestSupport {

    static final String OVERRIDDEN = "https://login.example.test/api/auth/oauth2/callback/kakao";

    @Autowired
    MockMvc mockMvc;

    @Test
    void KAKAO_REDIRECT_URI_를_주면_인가_요청의_redirect_uri_가_그_값이다() throws Exception {
        String location = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getHeader("Location");

        assertThat(LoginRedirects.queryParams(location)).containsEntry("redirect_uri", OVERRIDDEN);
    }
}
