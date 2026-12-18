package kr.co.tororang.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.net.URI;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * local·local-fake 프로필의 API 문서 확인(결정 20261218-auth-api-docs-profile): 로그인 없이 200.
 * /swagger-ui.html 은 springdoc 이 UI 첫 화면(/swagger-ui/index.html)으로 보내므로, 같은 서버 안의 이동은 한 번 따라가 200 인지 본다.
 */
public final class ApiDocsAssertions {

    private ApiDocsAssertions() {
    }

    public static void assertApiDocsOpenWithoutLogin(MockMvc mockMvc) throws Exception {
        MvcResult docs = mockMvc.perform(get("/v3/api-docs")).andReturn();
        assertThat(docs.getResponse().getStatus()).as("/v3/api-docs 상태").isEqualTo(200);
        assertThat(docs.getResponse().getContentAsString()).as("/v3/api-docs 본문").contains("\"openapi\"");
    }

    public static void assertSwaggerUiOpenWithoutLogin(MockMvc mockMvc) throws Exception {
        MvcResult ui = mockMvc.perform(get("/swagger-ui.html")).andReturn();
        int status = ui.getResponse().getStatus();
        if (status >= 300 && status < 400) {
            URI next = URI.create(ui.getResponse().getHeader("Location"));
            assertThat(next.getPath()).as("Swagger UI 이동 경로").startsWith("/swagger-ui/");
            String target = next.getRawQuery() == null ? next.getPath() : next.getPath() + "?" + next.getRawQuery();
            ui = mockMvc.perform(get(target)).andReturn();
            status = ui.getResponse().getStatus();
        }
        assertThat(status).as("/swagger-ui.html 상태").isEqualTo(200);
    }
}
