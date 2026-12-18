package kr.co.tororang.auth;

import java.util.UUID;

import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.client.endpoint.OAuth2AccessTokenResponseClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.stereotype.Component;

/**
 * 공급자 경계: 콜백의 code 를 공급자 토큰으로 바꾼다(공급자 토큰 엔드포인트 호출).
 * 로그인(oauth2Login)은 이 빈으로 토큰을 받는다. 테스트는 이 빈을 테스트 더블로 바꾼다.
 * 공급자 토큰은 사용자 정보 조회에만 쓰고 저장하지 않는다(결정 20261218-auth-db).
 * local-fake 프로필이면 네트워크 없이 가짜 토큰을 준다(결정 20261218-auth-logout-relogin-fake 8·10).
 */
@Component
public class SocialAccessTokenResponseClient
        implements OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> {

    /** 공급자 토큰 응답 오류(→ PROVIDER_ERROR) */
    static final String INVALID_TOKEN_RESPONSE = "invalid_token_response";

    private final OAuth2AccessTokenResponseClient<OAuth2AuthorizationCodeGrantRequest> delegate;
    private final boolean localFake;

    /** 공급자 호출에 시간 제한(app.oauth.http.*)을 둔다. 결정 20261218-auth-provider-timeout. */
    public SocialAccessTokenResponseClient(Environment environment, SocialOAuthHttpProperties httpProperties) {
        this.localFake = environment.matchesProfiles(SecurityConfig.LOCAL_FAKE_PROFILE);
        RestClientAuthorizationCodeTokenResponseClient client = new RestClientAuthorizationCodeTokenResponseClient();
        client.setRestClient(SocialOAuthHttpClients.tokenRestClient(httpProperties));
        this.delegate = client;
    }

    @Override
    public OAuth2AccessTokenResponse getTokenResponse(OAuth2AuthorizationCodeGrantRequest grantRequest) {
        if (localFake) {
            return OAuth2AccessTokenResponse.withToken("local-fake-" + UUID.randomUUID())
                    .tokenType(OAuth2AccessToken.TokenType.BEARER)
                    .expiresIn(3600)
                    .build();
        }
        try {
            return delegate.getTokenResponse(grantRequest);
        } catch (RuntimeException e) {
            // 공급자가 준 오류 코드(invalid_grant 등)·통신 오류·시간 초과를 모두 공급자 토큰 응답 오류로 본다.
            // 설명에는 공급자 응답을 담지 않는다(로그·화면에 새지 않게).
            throw new OAuth2AuthorizationException(new OAuth2Error(INVALID_TOKEN_RESPONSE), e);
        }
    }
}
