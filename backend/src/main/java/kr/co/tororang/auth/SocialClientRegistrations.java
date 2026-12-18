package kr.co.tororang.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.AuthenticationMethod;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

/**
 * 공급자 키 설정으로 켤 공급자의 ClientRegistration 을 만든다.
 * 키(clientId)가 비면 그 공급자는 꺼진다. local-fake 면 키 없이도 카카오를 가짜 공급자로 켠다.
 * 1차는 카카오만 만든다. 결정 20261218-auth-oauth-flow.
 */
public final class SocialClientRegistrations {

    /** 1차에 로그인에 쓰는(설정된) 공급자. 이 밖의 공급자 경로는 404 다(결정 20261218-auth-login-hardening 4). */
    public static final Set<OAuthProvider> SUPPORTED = Set.of(OAuthProvider.KAKAO);

    /** 카카오 공개 문서(REST API) 기준 주소 */
    static final String KAKAO_AUTHORIZATION_URI = "https://kauth.kakao.com/oauth/authorize";
    static final String KAKAO_TOKEN_URI = "https://kauth.kakao.com/oauth/token";
    static final String KAKAO_USER_INFO_URI = "https://kapi.kakao.com/v2/user/me";
    /**
     * 닉네임 하나만 요청한다. 이메일(account_email)은 요청하지 않아 카카오 회원의 email 은 늘 null 이다.
     * 결정 20261218-auth-kakao-scope-nickname-only(결정 20261218-auth-login-hardening 5 의 scope 를 바꿈).
     */
    static final List<String> KAKAO_SCOPES = List.of("profile_nickname");

    /** local-fake 가짜 인가 화면(FakeOAuthProviderController). 같은 서버의 상대 경로다. */
    public static final String FAKE_AUTHORIZATION_PATH = "/api/fake-oauth/authorize";
    /**
     * local-fake 의 토큰·사용자 정보 주소 자리. 가짜 공급자의 code 교환·사용자 정보 조회는 앱 안에서 처리하고
     * 이 주소로 요청을 보내지 않는다(결정 20261218-auth-logout-relogin-fake 8). ClientRegistration 이 값을 요구해서 둔다.
     */
    static final String FAKE_TOKEN_PATH = "/api/fake-oauth/token";
    static final String FAKE_USER_INFO_PATH = "/api/fake-oauth/user";
    static final String FAKE_CLIENT_ID = "local-fake";

    private SocialClientRegistrations() {
    }

    /**
     * @param properties 공급자 키 설정
     * @param localFake  local-fake 프로필이 켜져 있으면 true
     * @return 켜진 공급자의 등록 목록(registrationId = OAuthProvider.registrationId()). 켜진 것이 없으면 빈 목록
     */
    public static List<ClientRegistration> build(SocialOAuthProperties properties, boolean localFake) {
        List<ClientRegistration> registrations = new ArrayList<>();
        SocialOAuthProperties.Provider kakao = properties == null ? null : properties.kakao();
        if (localFake) {
            registrations.add(fakeKakao(kakao));
        } else if (kakao != null && hasText(kakao.clientId())) {
            registrations.add(kakao(kakao));
        }
        // 네이버(AU1.1)는 2차. 1차에는 키가 있어도 켜지 않는다(결정 20261218-auth-scope-member).
        return List.copyOf(registrations);
    }

    private static ClientRegistration kakao(SocialOAuthProperties.Provider kakao) {
        ClientRegistration.Builder builder = kakaoBase(kakao)
                .clientId(kakao.clientId().strip())
                .authorizationUri(KAKAO_AUTHORIZATION_URI)
                .tokenUri(KAKAO_TOKEN_URI)
                .userInfoUri(KAKAO_USER_INFO_URI);
        if (hasText(kakao.clientSecret())) {
            builder.clientSecret(kakao.clientSecret())
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
        } else {
            builder.clientAuthenticationMethod(ClientAuthenticationMethod.NONE);
        }
        return builder.build();
    }

    private static ClientRegistration fakeKakao(SocialOAuthProperties.Provider kakao) {
        return kakaoBase(kakao)
                .clientId(FAKE_CLIENT_ID)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationUri(FAKE_AUTHORIZATION_PATH)
                .tokenUri(FAKE_TOKEN_PATH)
                .userInfoUri(FAKE_USER_INFO_PATH)
                .build();
    }

    private static ClientRegistration.Builder kakaoBase(SocialOAuthProperties.Provider kakao) {
        return ClientRegistration.withRegistrationId(OAuthProvider.KAKAO.registrationId())
                .clientName("Kakao")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(kakao == null ? null : kakao.redirectUri())
                .scope(KAKAO_SCOPES)
                .userInfoAuthenticationMethod(AuthenticationMethod.HEADER)
                .userNameAttributeName("id");
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
