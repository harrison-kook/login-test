package kr.co.tororang.auth;

import java.util.List;

import org.springframework.security.oauth2.client.registration.ClientRegistration;

/**
 * 공급자 키 설정으로 켤 공급자의 ClientRegistration 을 만든다.
 * 키(clientId)가 비면 그 공급자는 꺼진다. local-fake 면 키 없이도 카카오를 가짜 공급자로 켠다.
 * 1차는 카카오만 만든다. 결정 20261218-auth-oauth-flow.
 */
public final class SocialClientRegistrations {

    private SocialClientRegistrations() {
    }

    /**
     * @param properties 공급자 키 설정
     * @param localFake  local-fake 프로필이 켜져 있으면 true
     * @return 켜진 공급자의 등록 목록(registrationId = OAuthProvider.registrationId()). 켜진 것이 없으면 빈 목록
     */
    public static List<ClientRegistration> build(SocialOAuthProperties properties, boolean localFake) {
        throw new UnsupportedOperationException("구현 전");
    }
}
