package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginSessions;

/**
 * AU1.3 로그아웃: POST /api/auth/logout, CSRF 토큰 필요, 우리 서비스 세션만 끝낸다(결정 20261218-auth-session).
 * CSRF 토큰은 쿠키 XSRF-TOKEN 값을 요청 헤더 X-XSRF-TOKEN 으로 보낸다.
 * 성공은 204 No Content, 미로그인이어도 CSRF 가 맞으면 204(결정 20261218-auth-logout-relogin-fake).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class LogoutApiTest extends IntegrationTestSupport {

    private static final String LOGOUT = "/api/auth/logout";
    private static final String XSRF_VALUE = "1f0c6a52-6b0e-4c7e-9d36-6f2f8b1a9c11";

    @Autowired
    MockMvc mockMvc;

    // 정상
    @Test
    void CSRF_토큰이_있는_POST_로그아웃은_세션을_끝낸다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(201L, "로그아웃회원", null);

        MvcResult result = mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", XSRF_VALUE)).andReturn();

        assertThat(result.getResponse().getStatus()).as("로그아웃 응답 상태").isEqualTo(204);
        assertThat(session.isInvalid()).as("세션 종료").isTrue();
    }

    @Test
    void 로그아웃한_뒤에는_같은_세션으로_내_정보를_볼_수_없다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(202L, "로그아웃회원2", null);
        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk());

        mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", XSRF_VALUE));

        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void 쿠키_XSRF_TOKEN_값을_헤더_X_XSRF_TOKEN_으로_보내면_로그아웃된다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(203L, "쿠키토큰회원", null);

        MvcResult result = mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", XSRF_VALUE)).andReturn();

        assertThat(result.getResponse().getStatus()).as("로그아웃 응답 상태").isEqualTo(204);
        assertThat(session.isInvalid()).as("세션 종료").isTrue();
    }

    // 정상: 세션 쿠키 삭제(결정 20261218-auth-a11y-and-review-nits 5)
    @Test
    void 로그아웃_응답은_JSESSIONID_쿠키를_지운다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(208L, "쿠키삭제회원", null);

        MvcResult result = mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("JSESSIONID", session.getId()))
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", XSRF_VALUE)).andReturn();

        assertThat(result.getResponse().getStatus()).as("로그아웃 응답 상태").isEqualTo(204);
        assertThat(result.getResponse().getHeaders("Set-Cookie"))
                .as("JSESSIONID 를 지우는 Set-Cookie(Max-Age=0)")
                .anySatisfy(header -> assertThat(header).startsWith("JSESSIONID=").contains("Max-Age=0"));
    }

    // 경계: 미로그인 로그아웃(멱등)
    @Test
    void 미로그인이어도_CSRF_토큰이_맞으면_로그아웃은_204() throws Exception {
        mockMvc.perform(post(LOGOUT)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", XSRF_VALUE))
                .andExpect(status().isNoContent());
    }

    @Test
    void 미로그인이어도_CSRF_토큰이_없으면_403() throws Exception {
        mockMvc.perform(post(LOGOUT)).andExpect(status().isForbidden());
    }

    // 권한(CSRF)
    @Test
    void CSRF_토큰이_없으면_403이고_로그인이_유지된다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(204L, "토큰없음회원", null);

        mockMvc.perform(post(LOGOUT).session(session)).andExpect(status().isForbidden());

        assertThat(session.isInvalid()).as("세션 종료").isFalse();
        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk());
    }

    @Test
    void 헤더_토큰이_쿠키_토큰과_다르면_403이고_로그인이_유지된다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(205L, "토큰불일치회원", null);

        mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-XSRF-TOKEN", "9a9a9a9a-0000-4000-8000-000000000000"))
                .andExpect(status().isForbidden());

        assertThat(session.isInvalid()).as("세션 종료").isFalse();
        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk());
    }

    @Test
    void 쿠키_토큰을_다른_헤더_이름으로_보내면_403() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(206L, "헤더이름회원", null);

        mockMvc.perform(post(LOGOUT).session(session)
                .cookie(new Cookie("XSRF-TOKEN", XSRF_VALUE))
                .header("X-CSRF-TOKEN", XSRF_VALUE))
                .andExpect(status().isForbidden());

        assertThat(session.isInvalid()).as("세션 종료").isFalse();
    }

    // 경계: 로그아웃은 POST 만
    @Test
    void GET_으로는_로그아웃되지_않는다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(207L, "GET회원", null);

        mockMvc.perform(get(LOGOUT).session(session));

        assertThat(session.isInvalid()).as("세션 종료").isFalse();
        mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk());
    }
}
