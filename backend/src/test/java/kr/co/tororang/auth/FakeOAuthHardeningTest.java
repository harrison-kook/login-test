package kr.co.tororang.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginSessions;
import kr.co.tororang.support.TestKakao;

/**
 * 기본 프로필에는 가짜 공급자 경로가 없다. 로그인한 세션이어도 404 이고 code 를 붙여 보내지 않는다
 * (결정 20261218-auth-oauth-flow, 20261218-auth-login-hardening).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class FakeOAuthHardeningTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Test
    void 기본_프로필에서는_로그인한_세션이어도_가짜_인가_경로가_404() throws Exception {
        mockMvc.perform(get("/api/fake-oauth/authorize")
                .session(LoginSessions.loggedIn(401L, "가짜경로회원", null))
                .param("redirect_uri", TestKakao.DEFAULT_REDIRECT_URI)
                .param("state", "fake-state-401"))
                .andExpect(status().isNotFound())
                .andExpect(header().doesNotExist("Location"));
    }
}
