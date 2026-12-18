package kr.co.tororang.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;

import org.hamcrest.Matchers;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * local-fake 로그인 전 과정(결정 20261218-auth-oauth-flow, 20261218-auth-logout-relogin-fake):
 * 로그인 시작 → 가짜 인가 화면 → 콜백 → / → /api/me. 네트워크 없이 앱 안에서 끝난다.
 * 가짜 사용자는 공급자 사용자 ID local-fake-1, 닉네임 '로컬 사용자', 이메일 없음.
 */
public final class LocalFakeLogin {

    public static final String FAKE_AUTHORIZE_PATH = "/api/fake-oauth/authorize";
    public static final String FAKE_PROVIDER_USER_ID = "local-fake-1";
    public static final String FAKE_NICKNAME = "로컬 사용자";

    private LocalFakeLogin() {
    }

    /** 같은 서버 안의 이동 주소를 MockMvc 요청 경로(경로+쿼리)로 바꾼다. */
    private static String pathAndQuery(String location) {
        URI uri = URI.create(location);
        return uri.getRawQuery() == null ? uri.getRawPath() : uri.getRawPath() + "?" + uri.getRawQuery();
    }

    /** 전 과정을 거쳐 로그인한 세션. 각 단계의 이동을 확인한다. */
    public static MockHttpSession loginThroughFakeProvider(MockMvc mockMvc) throws Exception {
        MvcResult start = mockMvc.perform(get("/api/auth/oauth2/authorization/kakao"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession session = (MockHttpSession) start.getRequest().getSession(false);
        String authorize = start.getResponse().getHeader("Location");
        assertThat(URI.create(authorize).getPath()).as("가짜 인가 화면 경로").isEqualTo(FAKE_AUTHORIZE_PATH);

        MvcResult authorized = mockMvc.perform(get(pathAndQuery(authorize)).session(session))
                .andExpect(status().is3xxRedirection()).andReturn();
        String callback = authorized.getResponse().getHeader("Location");
        assertThat(URI.create(callback).getPath()).as("콜백 경로").isEqualTo("/api/auth/oauth2/callback/kakao");

        MvcResult loggedIn = mockMvc.perform(get(pathAndQuery(callback)).session(session))
                .andExpect(LoginRedirects.redirectsToHome())
                .andReturn();
        return (MockHttpSession) loggedIn.getRequest().getSession(false);
    }

    /** 로그인한 세션의 /api/me 가 가짜 사용자다. */
    public static void assertLoggedInAsFakeUser(MockMvc mockMvc, MockHttpSession session) throws Exception {
        mockMvc.perform(get("/api/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").isNumber())
                .andExpect(jsonPath("$.nickname").value(FAKE_NICKNAME))
                .andExpect(jsonPath("$.email").value(Matchers.nullValue()));
    }
}
