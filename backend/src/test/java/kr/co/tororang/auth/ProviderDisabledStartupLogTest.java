package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;

import kr.co.tororang.Application;
import kr.co.tororang.support.PostgresTestDatabase;

/**
 * 키가 비면 앱 시작 때 경고 로그에 꺼진 공급자와 비어 있는 환경변수 이름을 남긴다. 값은 남기지 않는다
 * (결정 20261218-auth-oauth-flow). 컨텍스트 캐시와 섞이지 않게 앱을 직접 띄운다.
 */
@ExtendWith(OutputCaptureExtension.class)
class ProviderDisabledStartupLogTest {

    private static final String SECRET_VALUE = "kakao-secret-value-must-not-be-logged";

    private ConfigurableApplicationContext run(String... kakaoArgs) {
        List<String> args = new java.util.ArrayList<>(List.of(
                "--server.port=0",
                "--spring.datasource.url=" + PostgresTestDatabase.container().getJdbcUrl(),
                "--spring.datasource.username=" + PostgresTestDatabase.container().getUsername(),
                "--spring.datasource.password=" + PostgresTestDatabase.container().getPassword(),
                "--spring.datasource.hikari.maximum-pool-size=2"));
        args.addAll(Arrays.asList(kakaoArgs));
        return new SpringApplicationBuilder(Application.class).run(args.toArray(String[]::new));
    }

    @Test
    void KAKAO_CLIENT_ID_가_비면_시작_경고_로그에_공급자와_변수_이름만_남긴다(CapturedOutput output) {
        try (ConfigurableApplicationContext context = run("--KAKAO_CLIENT_ID=",
                "--KAKAO_CLIENT_SECRET=" + SECRET_VALUE)) {
            assertThat(context.isActive()).as("앱이 뜬다").isTrue();
        }

        List<String> warnLines = output.getAll().lines()
                .filter(line -> line.contains("WARN") && line.contains("KAKAO_CLIENT_ID"))
                .toList();
        assertThat(warnLines).as("꺼진 공급자(kakao)와 비어 있는 변수 이름 KAKAO_CLIENT_ID 를 담은 WARN 로그").isNotEmpty();
        assertThat(output.getAll()).doesNotContain(SECRET_VALUE);
    }
}
