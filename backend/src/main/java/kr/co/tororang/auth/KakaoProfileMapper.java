package kr.co.tororang.auth;

import java.util.Map;

/** 카카오 사용자 정보 응답(/v2/user/me 속성)을 SocialProfile 로 바꾼다. */
public class KakaoProfileMapper {

    /**
     * @throws SocialLoginException 닉네임이 없으면 MISSING_REQUIRED_ATTRIBUTE
     */
    public SocialProfile map(Map<String, Object> attributes) {
        throw new UnsupportedOperationException("구현 전");
    }
}
