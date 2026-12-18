package kr.co.tororang;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import kr.co.tororang.support.ApiDocsAssertions;
import kr.co.tororang.support.IntegrationTestSupport;

/** local 프로필: API 문서·Swagger UI 를 로그인 없이 볼 수 있다(결정 20261218-auth-api-docs-profile). */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@ActiveProfiles("local")
@AutoConfigureMockMvc
class ApiDocsLocalProfileTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;

    @Test
    void local_프로필은_로그인_없이_API_문서가_200() throws Exception {
        ApiDocsAssertions.assertApiDocsOpenWithoutLogin(mockMvc);
    }

    @Test
    void local_프로필은_로그인_없이_Swagger_UI_가_200() throws Exception {
        ApiDocsAssertions.assertSwaggerUiOpenWithoutLogin(mockMvc);
    }
}
