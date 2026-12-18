package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LocalFakeLogin;

/**
 * local-fake 프로필이면 KAKAO_CLIENT_ID 가 있어도 늘 가짜 공급자를 쓴다(결정 20261218-auth-logout-relogin-fake 10).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@ActiveProfiles("local-fake")
@AutoConfigureMockMvc
class LocalFakeWithKakaoKeyTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 키가_있어도_로그인_시작은_실제_카카오가_아니라_가짜_인가_화면으로_보낸다() throws Exception {
        String location = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getHeader("Location");

        URI uri = URI.create(location);
        assertThat(uri.getHost()).as("이동 호스트").isNotEqualTo("kauth.kakao.com");
        assertThat(uri.getPath()).isEqualTo(LocalFakeLogin.FAKE_AUTHORIZE_PATH);
    }

    @Test
    void 키가_있어도_가짜_공급자로_로그인_전_과정이_성공한다() throws Exception {
        MockHttpSession session = LocalFakeLogin.loginThroughFakeProvider(mockMvc);

        LocalFakeLogin.assertLoggedInAsFakeUser(mockMvc, session);
    }
}
