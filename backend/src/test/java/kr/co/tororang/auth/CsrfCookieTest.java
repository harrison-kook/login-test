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
 * CSRF 는 SPA 방식(결정 20261218-auth-session, 20261218-auth-login-hardening).
 * XSRF-TOKEN 쿠키는 HttpOnly 가 아니고 모든 응답에서 내려오며, 쿠키 원값을 X-XSRF-TOKEN 헤더로 보내면 로그아웃된다.
 * 로그아웃 성공 응답 코드는 미결(20261218-auth-logout-response)이라 400 미만만 본다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class CsrfCookieTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    private static Cookie xsrfCookieOf(MvcResult result) {
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(cookie).as("XSRF-TOKEN 쿠키").isNotNull();
        assertThat(cookie.getValue()).as("XSRF-TOKEN 값").isNotBlank();
        assertThat(cookie.isHttpOnly()).as("HttpOnly(스크립트가 읽어야 한다)").isFalse();
        return cookie;
    }

    @Test
    void 미로그인_서버_상태_응답에도_HttpOnly_가_아닌_XSRF_TOKEN_쿠키가_온다() throws Exception {
        xsrfCookieOf(mockMvc.perform(get("/api/health")).andExpect(status().isOk()).andReturn());
    }

    @Test
    void 로그인_뒤_내_정보_응답에도_HttpOnly_가_아닌_XSRF_TOKEN_쿠키가_온다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(301L, "쿠키회원", null);

        xsrfCookieOf(mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk()).andReturn());
    }

    @Test
    void 받은_XSRF_TOKEN_쿠키_원값을_X_XSRF_TOKEN_헤더로_보내면_로그아웃된다() throws Exception {
        MockHttpSession session = LoginSessions.loggedIn(302L, "원값회원", null);
        Cookie xsrf = xsrfCookieOf(mockMvc.perform(get("/api/me").session(session)).andReturn());

        MvcResult logout = mockMvc.perform(post("/api/auth/logout").session(session)
                .cookie(xsrf)
                .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andReturn();

        assertThat(logout.getResponse().getStatus()).as("로그아웃 응답 상태").isLessThan(400);
        assertThat(session.isInvalid()).as("세션 종료").isTrue();
    }
}
