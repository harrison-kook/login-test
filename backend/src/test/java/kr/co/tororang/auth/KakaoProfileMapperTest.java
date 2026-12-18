package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import kr.co.tororang.support.TestKakao;

/**
 * 카카오 사용자 정보 → SocialProfile. 닉네임 필수(없으면 MISSING_REQUIRED_ATTRIBUTE), 이메일 선택
 * (결정 20261218-auth-scope-member).
 */
class KakaoProfileMapperTest {

    private final KakaoProfileMapper mapper = new KakaoProfileMapper();

    // 정상
    @Test
    void 카카오_ID_닉네임_이메일을_옮긴다() {
        SocialProfile profile = mapper.map(TestKakao.attributes(3001L, "카카오닉", "kakao-3001@example.com"));

        assertThat(profile).isEqualTo(
                new SocialProfile(OAuthProvider.KAKAO, "3001", "카카오닉", "kakao-3001@example.com"));
    }

    // 경계
    @Test
    void 이메일이_없어도_매핑하고_email_은_null() {
        SocialProfile profile = mapper.map(TestKakao.attributes(3002L, "이메일없는닉", null));

        assertThat(profile).isEqualTo(new SocialProfile(OAuthProvider.KAKAO, "3002", "이메일없는닉", null));
    }

    @Test
    void int_범위를_넘는_카카오_ID_도_그대로_문자열로_옮긴다() {
        SocialProfile profile = mapper.map(TestKakao.attributes(4_000_000_001L, "큰아이디", null));

        assertThat(profile.providerUserId()).isEqualTo("4000000001");
    }

    // 오류: 필수 항목(닉네임) 없음
    @Test
    void 닉네임이_없으면_MISSING_REQUIRED_ATTRIBUTE() {
        assertMissingRequired(TestKakao.attributes(3003L, null, "kakao-3003@example.com"));
    }

    @Test
    void 프로필이_없으면_MISSING_REQUIRED_ATTRIBUTE() {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3004L);
        attributes.put("kakao_account", Map.of("email", "kakao-3004@example.com"));

        assertMissingRequired(attributes);
    }

    @Test
    void 카카오_계정_정보가_없으면_MISSING_REQUIRED_ATTRIBUTE() {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3005L);

        assertMissingRequired(attributes);
    }

    @Test
    void 닉네임_값이_null_이면_MISSING_REQUIRED_ATTRIBUTE() {
        Map<String, Object> profile = new HashMap<>();
        profile.put("nickname", null);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3006L);
        attributes.put("kakao_account", Map.of("profile", profile));

        assertMissingRequired(attributes);
    }

    private void assertMissingRequired(Map<String, Object> attributes) {
        SocialLoginException e = catchThrowableOfType(SocialLoginException.class, () -> mapper.map(attributes));
        assertThat(e).as("SocialLoginException").isNotNull();
        assertThat(e.errorCode()).isEqualTo(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
    }
}
