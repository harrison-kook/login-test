package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import kr.co.tororang.support.TestKakao;

/**
 * 카카오 사용자 정보 → SocialProfile(결정 20261218-auth-scope-member, 20261218-auth-logout-relogin-fake).
 * 닉네임은 kakao_account.profile.nickname 만, 앞뒤 공백을 지운 값. 없거나 비면 null(필수 검사는 첫 로그인 때 회원 처리에서).
 * 이메일 선택. id 가 없으면 PROVIDER_ERROR.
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

    @Test
    void 닉네임_앞뒤_공백을_지운다() {
        SocialProfile profile = mapper.map(TestKakao.attributes(3007L, "  공백닉  ", null));

        assertThat(profile.nickname()).isEqualTo("공백닉");
    }

    // 닉네임 없음: 실패가 아니라 null(첫 로그인 MISSING 은 MemberServiceTest·SocialOAuth2UserServiceTest·콜백 HTTP 테스트에서 본다)
    @Test
    void 닉네임이_없으면_닉네임은_null() {
        assertNicknameAbsent(TestKakao.attributes(3003L, null, "kakao-3003@example.com"), "3003");
    }

    @Test
    void 프로필이_없으면_닉네임은_null() {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3004L);
        attributes.put("kakao_account", Map.of("email", "kakao-3004@example.com"));

        assertNicknameAbsent(attributes, "3004");
    }

    @Test
    void 카카오_계정_정보가_없으면_닉네임은_null() {
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3005L);

        assertNicknameAbsent(attributes, "3005");
    }

    @Test
    void 닉네임_값이_null_이면_닉네임은_null() {
        Map<String, Object> profile = new HashMap<>();
        profile.put("nickname", null);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("id", 3006L);
        attributes.put("kakao_account", Map.of("profile", profile));

        assertNicknameAbsent(attributes, "3006");
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " ", "   ", "\t" })
    void 닉네임이_비었거나_공백뿐이면_닉네임은_null(String blank) {
        assertNicknameAbsent(TestKakao.attributes(3008L, blank, null), "3008");
    }

    @Test
    void properties_nickname_만_있으면_쓰지_않고_닉네임은_null() {
        Map<String, Object> attributes = TestKakao.attributes(3009L, null, null);
        attributes.put("properties", Map.of("nickname", "예전위치닉"));

        assertNicknameAbsent(attributes, "3009");
    }

    @Test
    void properties_nickname_이_있어도_kakao_account_profile_nickname_을_쓴다() {
        Map<String, Object> attributes = TestKakao.attributes(3010L, "새위치닉", null);
        attributes.put("properties", Map.of("nickname", "예전위치닉"));

        assertThat(mapper.map(attributes).nickname()).isEqualTo("새위치닉");
    }

    // 오류: id 없음
    @Test
    void id_가_없으면_PROVIDER_ERROR() {
        Map<String, Object> attributes = TestKakao.attributes(3011L, "아이디없음", null);
        attributes.remove("id");

        SocialLoginException e = catchThrowableOfType(SocialLoginException.class, () -> mapper.map(attributes));
        assertThat(e).as("SocialLoginException").isNotNull();
        assertThat(e.errorCode()).isEqualTo(SocialLoginErrorCode.PROVIDER_ERROR);
    }

    private void assertNicknameAbsent(Map<String, Object> attributes, String expectedId) {
        SocialProfile profile = mapper.map(attributes);
        assertThat(profile.provider()).isEqualTo(OAuthProvider.KAKAO);
        assertThat(profile.providerUserId()).isEqualTo(expectedId);
        assertThat(profile.nickname()).as("닉네임").isNull();
    }
}
