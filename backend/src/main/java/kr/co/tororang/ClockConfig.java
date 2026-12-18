package kr.co.tororang;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** 시각을 쓰는 곳은 Clock 을 주입받는다(테스트에서 고정 시각으로 바꾼다). */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
