package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.transaction.support.TransactionTemplate;

import kr.co.tororang.member.MemberService;
import kr.co.tororang.member.SocialAccountRepository;
import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.TestClockConfig;
import kr.co.tororang.support.TestKakao;

/**
 * 공급자 사용자 정보 → 회원 로그인(결정 20261218-auth-scope-member, 20261218-auth-session, 20261218-auth-oauth-flow).
 * 공급자 경계(사용자 정보 조회 delegate)는 테스트 더블이고, 회원 처리는 실제 DB 로 본다.
 * 공급자 사용자 ID 는 이 클래스 전용(92xxxx)으로 고정한다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@Import(TestClockConfig.class)
class SocialOAuth2UserServiceTest extends IntegrationTestSupport {

    @Autowired
    MemberService memberService;
    @Autowired
    SocialAccountRepository socialAccountRepository;
    @Autowired
    TransactionTemplate tx;

    private Long memberIdOf(String providerUserId) {
        return tx.execute(status -> socialAccountRepository.findByProviderAndProviderUserId("kakao", providerUserId)
                .orElseThrow(() -> new AssertionError("연결된 공급자 계정이 없다: kakao/" + providerUserId))
                .getMember().getId());
    }

    /** 공급자 사용자 정보 조회 테스트 더블: 정해 둔 사용자 정보를 돌려준다. */
    private SocialOAuth2UserService serviceReturning(long kakaoId, String nickname, String email) {
        OAuth2UserService<OAuth2UserRequest, OAuth2User> fakeProvider =
                request -> TestKakao.providerUser(TestKakao.attributes(kakaoId, nickname, email));
        return new SocialOAuth2UserService(fakeProvider, new KakaoProfileMapper(), memberService);
    }

    // 정상
    @Test
    void 카카오_사용자_정보로_로그인하면_회원_정보를_담은_로그인_주체를_준다() {
        OAuth2User user = serviceReturning(920001L, "카카오로그인", "login-920001@example.com")
                .loadUser(TestKakao.userRequest());

        assertThat(user).isInstanceOf(SocialLoginPrincipal.class);
        SocialLoginPrincipal principal = (SocialLoginPrincipal) user;
        Long memberId = memberIdOf("920001");
        assertThat(principal.memberId()).isEqualTo(memberId);
        assertThat(principal.nickname()).isEqualTo("카카오로그인");
        assertThat(principal.email()).isEqualTo("login-920001@example.com");
        assertThat(principal.provider()).isEqualTo(OAuthProvider.KAKAO);
        assertThat(principal.getName()).isEqualTo(String.valueOf(memberId));
    }

    @Test
    void 같은_카카오_계정으로_다시_로그인하면_같은_회원() {
        SocialOAuth2UserService service = serviceReturning(920002L, "다시로그인", null);

        SocialLoginPrincipal first = (SocialLoginPrincipal) service.loadUser(TestKakao.userRequest());
        SocialLoginPrincipal second = (SocialLoginPrincipal) service.loadUser(TestKakao.userRequest());

        assertThat(second.memberId()).isEqualTo(first.memberId());
    }

    // 경계: 이메일 선택
    @Test
    void 이메일이_없어도_로그인하고_email_은_null() {
        SocialLoginPrincipal principal = (SocialLoginPrincipal) serviceReturning(920003L, "이메일없음", null)
                .loadUser(TestKakao.userRequest());

        assertThat(principal.email()).isNull();
        assertThat(socialAccountRepository.findByProviderAndProviderUserId("kakao", "920003")).isPresent();
    }

    // 경계: 공급자 토큰은 세션(로그인 주체)에 담지 않는다
    @Test
    void 로그인_주체에는_공급자_액세스_토큰이_없다() {
        SocialLoginPrincipal principal = (SocialLoginPrincipal) serviceReturning(920004L, "토큰없음", null)
                .loadUser(TestKakao.userRequest());

        assertThat(String.valueOf(principal.getAttributes())).doesNotContain(TestKakao.ACCESS_TOKEN_VALUE);
        assertThat(principal.toString()).doesNotContain(TestKakao.ACCESS_TOKEN_VALUE);
    }

    // 오류: 필수 항목 없음
    @Test
    void 닉네임이_없으면_MISSING_REQUIRED_ATTRIBUTE_로_실패하고_회원을_만들지_않는다() {
        SocialOAuth2UserService service = serviceReturning(920005L, null, "no-nick-920005@example.com");

        OAuth2AuthenticationException e = catchThrowableOfType(OAuth2AuthenticationException.class,
                () -> service.loadUser(TestKakao.userRequest()));

        assertThat(e).as("인증 실패").isNotNull();
        assertThat(SocialLoginErrorCode.from(e)).isEqualTo(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
        assertThat(socialAccountRepository.findByProviderAndProviderUserId("kakao", "920005")).isEmpty();
    }

    // 재로그인(결정 20261218-auth-logout-relogin-fake)
    @Test
    void 다시_로그인할_때_닉네임이_없어도_저장된_닉네임으로_로그인한다() {
        SocialLoginPrincipal first = (SocialLoginPrincipal) serviceReturning(920006L, "저장된닉", null)
                .loadUser(TestKakao.userRequest());

        SocialLoginPrincipal again = (SocialLoginPrincipal) serviceReturning(920006L, null, null)
                .loadUser(TestKakao.userRequest());

        assertThat(again.memberId()).isEqualTo(first.memberId());
        assertThat(again.nickname()).isEqualTo("저장된닉");
    }

    @Test
    void 다시_로그인할_때_공급자_값이_달라도_로그인_주체는_가입_때_닉네임_이메일() {
        SocialLoginPrincipal first = (SocialLoginPrincipal) serviceReturning(920007L, "가입닉", "join-920007@example.com")
                .loadUser(TestKakao.userRequest());

        SocialLoginPrincipal again = (SocialLoginPrincipal) serviceReturning(920007L, "바뀐닉", "new-920007@example.com")
                .loadUser(TestKakao.userRequest());

        assertThat(again.memberId()).isEqualTo(first.memberId());
        assertThat(again.nickname()).isEqualTo("가입닉");
        assertThat(again.email()).isEqualTo("join-920007@example.com");
    }

    @Test
    void 첫_로그인인데_닉네임이_공백뿐이면_MISSING_REQUIRED_ATTRIBUTE_로_실패하고_회원을_만들지_않는다() {
        SocialOAuth2UserService service = serviceReturning(920008L, "   ", null);

        OAuth2AuthenticationException e = catchThrowableOfType(OAuth2AuthenticationException.class,
                () -> service.loadUser(TestKakao.userRequest()));

        assertThat(e).as("인증 실패").isNotNull();
        assertThat(SocialLoginErrorCode.from(e)).isEqualTo(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
        assertThat(socialAccountRepository.findByProviderAndProviderUserId("kakao", "920008")).isEmpty();
    }

    @Test
    void 카카오_응답에_id_가_없으면_PROVIDER_ERROR_로_실패한다() {
        OAuth2UserService<OAuth2UserRequest, OAuth2User> noIdProvider = request -> {
            java.util.Map<String, Object> attributes = TestKakao.attributes(920009L, "아이디없음", null);
            attributes.remove("id");
            attributes.put("connected_at", "2026-12-18T00:00:00Z");
            return new org.springframework.security.oauth2.core.user.DefaultOAuth2User(
                    java.util.List.of(), attributes, "connected_at");
        };
        SocialOAuth2UserService service =
                new SocialOAuth2UserService(noIdProvider, new KakaoProfileMapper(), memberService);

        OAuth2AuthenticationException e = catchThrowableOfType(OAuth2AuthenticationException.class,
                () -> service.loadUser(TestKakao.userRequest()));

        assertThat(e).as("인증 실패").isNotNull();
        assertThat(SocialLoginErrorCode.from(e)).isEqualTo(SocialLoginErrorCode.PROVIDER_ERROR);
    }

    // 오류: 공급자 사용자 정보 응답 오류
    @Test
    void 공급자_사용자_정보_조회가_실패하면_PROVIDER_ERROR_로_실패한다() {
        OAuth2UserService<OAuth2UserRequest, OAuth2User> failingProvider = request -> {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info_response"));
        };
        SocialOAuth2UserService service =
                new SocialOAuth2UserService(failingProvider, new KakaoProfileMapper(), memberService);

        OAuth2AuthenticationException e = catchThrowableOfType(OAuth2AuthenticationException.class,
                () -> service.loadUser(TestKakao.userRequest()));

        assertThat(e).as("인증 실패").isNotNull();
        assertThat(SocialLoginErrorCode.from(e)).isEqualTo(SocialLoginErrorCode.PROVIDER_ERROR);
    }
}
