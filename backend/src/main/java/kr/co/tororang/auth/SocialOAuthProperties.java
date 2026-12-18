package kr.co.tororang.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 공급자 키 설정(app.oauth.*). 값은 환경변수 KAKAO_CLIENT_ID 등으로만 받는다(결정 20261218-auth-oauth-flow).
 */
@ConfigurationProperties("app.oauth")
public record SocialOAuthProperties(Provider kakao, Provider naver) {

    public record Provider(String clientId, String clientSecret, String redirectUri) {
    }
}
