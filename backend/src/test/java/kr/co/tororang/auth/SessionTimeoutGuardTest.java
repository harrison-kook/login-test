package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.ServletContext;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kr.co.tororang.support.IntegrationTestSupport;

/**
 * 회귀 가드: 세션 만료는 30분(마지막 요청 기준, 결정 20261218-auth-session).
 * Spring Boot 기본값과 같아 구현 전부터 통과한다. 설정이 바뀌어 30분이 아니게 되는 것을 막는다.
 * 실제 서블릿 컨테이너에 적용된 값(분)을 본다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
class SessionTimeoutGuardTest extends IntegrationTestSupport {

    @Autowired
    ServletContext servletContext;

    @Test
    void 세션_만료는_30분() {
        assertThat(servletContext.getSessionTimeout()).isEqualTo(30);
    }
}
