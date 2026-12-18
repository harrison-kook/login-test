package kr.co.tororang.auth;

import java.util.Arrays;
import java.util.Optional;

/**
 * 간편로그인 공급자(AU1). registrationId 는 경로의 {provider} 와 social_account.provider 에 쓰는 값이다.
 * 1차는 KAKAO 만 로그인에 쓴다(결정 20261218-auth-scope-member).
 */
public enum OAuthProvider {
    KAKAO("kakao"),
    NAVER("naver");

    private final String registrationId;

    OAuthProvider(String registrationId) {
        this.registrationId = registrationId;
    }

    public String registrationId() {
        return registrationId;
    }

    /** registrationId(예: "kakao")로 공급자를 찾는다. 없으면 빈 값. */
    public static Optional<OAuthProvider> fromRegistrationId(String registrationId) {
        return Arrays.stream(values()).filter(p -> p.registrationId.equals(registrationId)).findFirst();
    }
}
