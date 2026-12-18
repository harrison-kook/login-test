package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;
import kr.co.tororang.support.TestKakao;

/**
 * local-fake 프로필: 키 없이도 카카오 로그인이 가짜 공급자로 동작한다(결정 20261218-auth-oauth-flow).
 * 가짜 인가 화면은 받은 redirect_uri 로 code 와 state 를 붙여 돌려보낸다(FakeOAuthProviderController).
 * 가짜 공급자의 code 교환·사용자 정보는 스텁·명세에 없어 여기서 보지 않는다.
 */
@SpringBootTest(properties = { "KAKAO_CLIENT_ID=", "KAKAO_CLIENT_SECRET=" })
@ActiveProfiles("local-fake")
@AutoConfigureMockMvc
class LocalFakeProfileTest extends IntegrationTestSupport {

    private static final String FAKE_AUTHORIZE_PATH = "/api/fake-oauth/authorize";

    @Autowired
    MockMvc mockMvc;

    @Test
    void 키가_없어도_로그인_시작은_가짜_공급자_인가_화면으로_보낸다() throws Exception {
        String location = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getHeader("Location");

        assertThat(URI.create(location).getPath()).isEqualTo(FAKE_AUTHORIZE_PATH);
        Map<String, String> params = LoginRedirects.queryParams(location);
        assertThat(params).containsEntry("redirect_uri", TestKakao.DEFAULT_REDIRECT_URI);
        assertThat(params.get("state")).as("state").isNotBlank();
    }

    @Test
    void 가짜_인가_화면은_미로그인도_열리고_redirect_uri_로_code_와_같은_state_를_붙여_돌려보낸다() throws Exception {
        String location = mockMvc.perform(get(FAKE_AUTHORIZE_PATH)
                .param("redirect_uri", TestKakao.DEFAULT_REDIRECT_URI)
                .param("state", "fake-state-abc"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getHeader("Location");

        URI uri = URI.create(location);
        assertThat(uri.getScheme() + "://" + uri.getAuthority() + uri.getPath())
                .isEqualTo(TestKakao.DEFAULT_REDIRECT_URI);
        Map<String, String> params = LoginRedirects.queryParams(location);
        assertThat(params).containsEntry("state", "fake-state-abc");
        assertThat(params.get("code")).as("code").isNotBlank();
    }
}
