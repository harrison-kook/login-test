package kr.co.tororang.support;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** 회원 처리 테스트용 시각. 테스트마다 set 으로 시각을 정한다. */
@TestConfiguration
public class TestClockConfig {

    public static final Instant DEFAULT_NOW = Instant.parse("2026-12-18T01:00:00Z");

    @Bean
    @Primary
    public MutableClock testClock() {
        return new MutableClock(DEFAULT_NOW);
    }
}
