package kr.co.tororang.support;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

/**
 * 카카오 공급자 경계의 테스트 값. 실제 카카오·네트워크에 붙지 않는다.
 * 사용자 정보 모양은 카카오 /v2/user/me 응답(id, kakao_account.profile.nickname, kakao_account.email)이다.
 */
public final class TestKakao {

    public static final String CLIENT_ID = "test-kakao-client-id";
    public static final String DEFAULT_REDIRECT_URI = "http://localhost:5173/api/auth/oauth2/callback/kakao";
    public static final String AUTHORIZATION_URI = "https://kauth.kakao.com/oauth/authorize";
    public static final String TOKEN_URI = "https://kauth.kakao.com/oauth/token";
    public static final String USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";
    public static final String ACCESS_TOKEN_VALUE = "fake-kakao-access-token-value";

    private TestKakao() {
    }

    /** 카카오 사용자 정보 속성. nickname·email 이 null 이면 그 항목을 넣지 않는다. */
    public static Map<String, Object> attributes(long id, String nickname, String email) {
        Map<String, Object> profile = new HashMap<>();
        if (nickname != null) {
            profile.put("nickname", nickname);
        }
        Map<String, Object> account = new HashMap<>();
        account.put("profile", profile);
        if (email != null) {
            account.put("email", email);
        }
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", id);
        attributes.put("kakao_account", account);
        return attributes;
    }

    public static ClientRegistration clientRegistration() {
        return ClientRegistration.withRegistrationId("kakao")
                .clientId(CLIENT_ID)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(DEFAULT_REDIRECT_URI)
                .authorizationUri(AUTHORIZATION_URI)
                .tokenUri(TOKEN_URI)
                .userInfoUri(USER_INFO_URI)
                .userNameAttributeName("id")
                .build();
    }

    public static OAuth2UserRequest userRequest() {
        OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, ACCESS_TOKEN_VALUE,
                Instant.parse("2026-12-18T00:00:00Z"), Instant.parse("2026-12-18T06:00:00Z"));
        return new OAuth2UserRequest(clientRegistration(), token);
    }

    /** 공급자 사용자 정보 조회 결과(테스트 더블이 돌려줄 값) */
    public static OAuth2User providerUser(Map<String, Object> attributes) {
        return new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, "id");
    }
}
