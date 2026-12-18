package kr.co.tororang.auth;

import java.util.Map;

/** 카카오 사용자 정보 응답(/v2/user/me 속성)을 SocialProfile 로 바꾼다. */
public class KakaoProfileMapper {

    /**
     * 닉네임은 kakao_account.profile.nickname 의 앞뒤 공백을 지운 값이다. 없거나 비면 null 로 둔다
     * (닉네임 필수 검사는 첫 로그인 때 회원 처리에서 한다. 결정 20261218-auth-logout-relogin-fake).
     *
     * @throws SocialLoginException id 가 없으면 PROVIDER_ERROR
     */
    public SocialProfile map(Map<String, Object> attributes) {
        throw new UnsupportedOperationException("구현 전");
    }
}
