package kr.co.tororang.auth;

import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.stereotype.Component;

/**
 * 공급자 경계: 콜백의 code 를 공급자 토큰으로 바꾼다(공급자 토큰 엔드포인트 호출).
 * 로그인(oauth2Login)은 이 빈으로 토큰을 받는다. 테스트는 이 빈을 테스트 더블로 바꾼다.
 * 공급자 토큰은 사용자 정보 조회에만 쓰고 저장하지 않는다(결정 20261218-auth-db).
 */
@Component
public class SocialAccessTokenResponseClient
        implements OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> {

    @Override
    public OAuth2AccessTokenResponse getTokenResponse(OAuth2AuthorizationCodeGrantRequest grantRequest) {
        throw new UnsupportedOperationException("구현 전");
    }
}
