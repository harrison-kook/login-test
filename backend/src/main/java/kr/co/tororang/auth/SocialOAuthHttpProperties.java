package kr.co.tororang.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 공급자(카카오 등) 토큰·사용자 정보 호출의 시간 제한(app.oauth.http.*).
 * SocialAccessTokenResponseClient 와 SocialUserInfoClient 의 공급자 호출에 적용한다.
 * 시간을 넘기면 PROVIDER_ERROR. 결정 20261218-auth-provider-timeout.
 *
 * @param connectTimeout 연결 시간 제한(기본 5초)
 * @param readTimeout    응답 대기 시간 제한(기본 10초)
 */
@ConfigurationProperties("app.oauth.http")
public record SocialOAuthHttpProperties(
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("10s") Duration readTimeout) {
}
