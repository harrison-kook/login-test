package kr.co.tororang.auth;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginSessions;

/**
 * GET /api/me — 로그인한 회원 정보, 미로그인 401(결정 20261218-auth-oauth-flow, 20261218-auth-screens-errors).
 * 로그인 상태는 서버 세션이다(결정 20261218-auth-session).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class MeApiTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    // 권한
    @Test
    void 미로그인이면_401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 미로그인이면_브라우저_요청이어도_로그인_화면으로_보내지_않고_401() throws Exception {
        mockMvc.perform(get("/api/me").accept(MediaType.TEXT_HTML))
                .andExpect(status().isUnauthorized());
    }

    // 정상
    @Test
    void 로그인한_세션이면_회원_ID_닉네임_이메일을_준다() throws Exception {
        mockMvc.perform(get("/api/me").session(LoginSessions.loggedIn(101L, "카카오회원", "me-101@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(101))
                .andExpect(jsonPath("$.nickname").value("카카오회원"))
                .andExpect(jsonPath("$.email").value("me-101@example.com"));
    }

    // 경계: 이메일은 선택
    @Test
    void 이메일이_없는_회원이면_email_은_null() throws Exception {
        mockMvc.perform(get("/api/me").session(LoginSessions.loggedIn(102L, "이메일없음", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(102))
                .andExpect(jsonPath("$.nickname").value("이메일없음"))
                .andExpect(jsonPath("$.email").value(nullValue()));
    }
}
