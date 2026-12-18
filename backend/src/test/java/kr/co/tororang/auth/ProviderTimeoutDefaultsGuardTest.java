package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kr.co.tororang.support.IntegrationTestSupport;

/**
 * 회귀 가드: 공급자 호출 시간 제한을 따로 주지 않으면 연결 5초, 응답 10초다(결정 20261218-auth-provider-timeout).
 * 실제 호출에 적용되는지는 ProviderReadTimeoutTest 에서 본다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
class ProviderTimeoutDefaultsGuardTest extends IntegrationTestSupport {

    @Autowired
    SocialOAuthHttpProperties httpProperties;

    @Test
    void 설정이_없으면_연결_5초_응답_10초() {
        assertThat(httpProperties.connectTimeout()).as("연결 시간 제한").isEqualTo(Duration.ofSeconds(5));
        assertThat(httpProperties.readTimeout()).as("응답 대기 시간 제한").isEqualTo(Duration.ofSeconds(10));
    }
}
