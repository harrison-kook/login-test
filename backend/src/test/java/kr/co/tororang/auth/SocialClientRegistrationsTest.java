package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

import kr.co.tororang.support.TestKakao;

/**
 * 공급자 키로 켤 공급자 정하기(결정 20261218-auth-oauth-flow, 20261218-auth-scope-member).
 * 키(clientId)가 없거나 공백이면 그 공급자만 꺼진다. secret 은 선택. 1차는 카카오만. local-fake 는 키 없이 카카오를 가짜 공급자로 켠다.
 */
class SocialClientRegistrationsTest {

    private static final String NAVER_REDIRECT = "http://localhost:5173/api/auth/oauth2/callback/naver";

    private static SocialOAuthProperties properties(String kakaoId, String kakaoSecret, String naverId) {
        return new SocialOAuthProperties(
                new SocialOAuthProperties.Provider(kakaoId, kakaoSecret, TestKakao.DEFAULT_REDIRECT_URI),
                new SocialOAuthProperties.Provider(naverId, naverId == null ? null : "naver-secret", NAVER_REDIRECT));
    }

    // 정상
    @Test
    void 카카오_키가_있으면_카카오_등록_하나() {
        List<ClientRegistration> registrations = SocialClientRegistrations.build(
                properties(TestKakao.CLIENT_ID, "", ""), false);

        assertThat(registrations).hasSize(1);
        ClientRegistration kakao = registrations.getFirst();
        assertThat(kakao.getRegistrationId()).isEqualTo(OAuthProvider.KAKAO.registrationId());
        assertThat(kakao.getClientId()).isEqualTo(TestKakao.CLIENT_ID);
        assertThat(kakao.getRedirectUri()).isEqualTo(TestKakao.DEFAULT_REDIRECT_URI);
        assertThat(kakao.getAuthorizationGrantType()).isEqualTo(AuthorizationGrantType.AUTHORIZATION_CODE);
        assertThat(kakao.getProviderDetails().getAuthorizationUri()).isEqualTo(TestKakao.AUTHORIZATION_URI);
        assertThat(kakao.getProviderDetails().getTokenUri()).isEqualTo(TestKakao.TOKEN_URI);
        assertThat(kakao.getProviderDetails().getUserInfoEndpoint().getUri()).isEqualTo(TestKakao.USER_INFO_URI);
        assertThat(kakao.getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName()).isEqualTo("id");
    }

    @Test
    void 카카오_secret_이_있으면_그_값을_쓴다() {
        ClientRegistration kakao = SocialClientRegistrations.build(
                properties(TestKakao.CLIENT_ID, "test-kakao-secret", ""), false).getFirst();

        assertThat(kakao.getClientSecret()).isEqualTo("test-kakao-secret");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " ", "   ", "\t" })
    void 카카오_secret_은_비어도_카카오는_켜진다(String secret) {
        assertThat(SocialClientRegistrations.build(properties(TestKakao.CLIENT_ID, secret, ""), false))
                .extracting(ClientRegistration::getRegistrationId)
                .containsExactly("kakao");
    }

    // 경계: 키가 없거나 공백
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " ", "   ", "\t" })
    void 카카오_키가_없거나_공백이면_카카오는_꺼진다(String clientId) {
        assertThat(SocialClientRegistrations.build(properties(clientId, "test-kakao-secret", ""), false)).isEmpty();
    }

    // 경계: 1차는 카카오만
    @Test
    void 일차에는_네이버_키가_있어도_네이버를_켜지_않는다() {
        assertThat(SocialClientRegistrations.build(properties("", "", "test-naver-client-id"), false)).isEmpty();
    }

    @Test
    void 카카오와_네이버_키가_모두_있어도_카카오만_켠다() {
        assertThat(SocialClientRegistrations.build(properties(TestKakao.CLIENT_ID, "", "test-naver-client-id"), false))
                .extracting(ClientRegistration::getRegistrationId)
                .containsExactly("kakao");
    }

    // 카카오 클라이언트 인증 방식·scope(카카오 공개 문서 기준, 결정 20261218-auth-login-hardening)
    @Test
    void 카카오_secret_이_있으면_클라이언트_인증은_CLIENT_SECRET_POST() {
        ClientRegistration kakao = SocialClientRegistrations.build(
                properties(TestKakao.CLIENT_ID, "test-kakao-secret", ""), false).getFirst();

        assertThat(kakao.getClientAuthenticationMethod()).isEqualTo(ClientAuthenticationMethod.CLIENT_SECRET_POST);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " ", "   ", "\t" })
    void 카카오_secret_이_없거나_공백이면_클라이언트_인증은_NONE(String secret) {
        ClientRegistration kakao = SocialClientRegistrations.build(
                properties(TestKakao.CLIENT_ID, secret, ""), false).getFirst();

        assertThat(kakao.getClientAuthenticationMethod()).isEqualTo(ClientAuthenticationMethod.NONE);
    }

    // 결정 20261218-auth-kakao-scope-nickname-only: scope 는 profile_nickname 하나, account_email 은 요청하지 않는다.
    @Test
    void 카카오_scope_는_profile_nickname_하나이고_account_email_은_요청하지_않는다() {
        ClientRegistration kakao = SocialClientRegistrations.build(
                properties(TestKakao.CLIENT_ID, "", ""), false).getFirst();

        assertThat(kakao.getScopes()).containsExactly("profile_nickname");
        assertThat(kakao.getScopes()).doesNotContain("account_email");
    }

    // local-fake
    @Test
    void local_fake_면_키가_없어도_카카오를_가짜_공급자로_켠다() {
        List<ClientRegistration> registrations = SocialClientRegistrations.build(properties("", "", ""), true);

        assertThat(registrations).hasSize(1);
        ClientRegistration kakao = registrations.getFirst();
        assertThat(kakao.getRegistrationId()).isEqualTo("kakao");
        assertThat(kakao.getRedirectUri()).isEqualTo(TestKakao.DEFAULT_REDIRECT_URI);
        assertThat(URI.create(kakao.getProviderDetails().getAuthorizationUri()).getPath())
                .isEqualTo("/api/fake-oauth/authorize");
    }
}
