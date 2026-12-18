package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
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
 * local-fake 프로필이 켜져 있으면 앱 시작 때 WARN 로그 한 줄에 가짜 공급자 사용 중·운영 금지를 남긴다.
 * 기본 프로필에서는 그 로그가 없다(결정 20261218-auth-a11y-and-review-nits 6).
 * 컨텍스트 캐시와 섞이지 않게 앱을 직접 띄운다(ProviderDisabledStartupLogTest 와 같은 방식).
 */
@ExtendWith(OutputCaptureExtension.class)
class LocalFakeStartupLogTest {

    private ConfigurableApplicationContext run(String... extraArgs) {
        List<String> args = new ArrayList<>(List.of(
                "--server.port=0",
                "--spring.datasource.url=" + PostgresTestDatabase.container().getJdbcUrl(),
                "--spring.datasource.username=" + PostgresTestDatabase.container().getUsername(),
                "--spring.datasource.password=" + PostgresTestDatabase.container().getPassword(),
                "--spring.datasource.hikari.maximum-pool-size=2",
                "--KAKAO_CLIENT_SECRET="));
        args.addAll(Arrays.asList(extraArgs));
        return new SpringApplicationBuilder(Application.class).run(args.toArray(String[]::new));
    }

    private static List<String> localFakeWarnLines(CapturedOutput output) {
        return output.getAll().lines()
                .filter(line -> line.contains("WARN") && line.contains("가짜 공급자") && line.contains("운영 금지"))
                .toList();
    }

    @Test
    void local_fake_프로필이면_시작_때_가짜_공급자_운영_금지_WARN_로그를_한_줄_남긴다(CapturedOutput output) {
        try (ConfigurableApplicationContext context = run("--spring.profiles.active=local-fake",
                "--KAKAO_CLIENT_ID=")) {
            assertThat(context.isActive()).as("앱이 뜬다").isTrue();
        }

        assertThat(localFakeWarnLines(output)).as("'가짜 공급자'와 '운영 금지'를 담은 WARN 로그").hasSize(1);
    }

    @Test
    void 기본_프로필이면_가짜_공급자_운영_금지_로그가_없다(CapturedOutput output) {
        try (ConfigurableApplicationContext context = run("--KAKAO_CLIENT_ID=test-kakao-client-id")) {
            assertThat(context.isActive()).as("앱이 뜬다").isTrue();
        }

        assertThat(localFakeWarnLines(output)).as("가짜 공급자 경고 로그").isEmpty();
    }
}
