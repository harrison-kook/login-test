package kr.co.tororang;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginSessions;

/**
 * 기본(운영) 프로필에는 API 문서·Swagger UI 경로가 없다. 로그인 여부와 상관없이 문서를 내주지 않는다
 * (결정 20261218-auth-api-docs-profile).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@AutoConfigureMockMvc
class ApiDocsDefaultProfileTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = { "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config",
            "/swagger-ui.html", "/swagger-ui/index.html" })
    void 로그인한_세션이어도_문서_경로는_404(String path) throws Exception {
        mockMvc.perform(get(path).session(LoginSessions.loggedIn(501L, "문서회원", null)))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = { "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config",
            "/swagger-ui.html", "/swagger-ui/index.html" })
    void 미로그인이면_문서를_내주지_않는다(String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path)).andReturn();

        assertThat(result.getResponse().getStatus()).as("응답 상태").isBetween(400, 499);
        assertThat(result.getResponse().getContentAsString()).doesNotContain("openapi").doesNotContain("swagger-ui");
    }
}
