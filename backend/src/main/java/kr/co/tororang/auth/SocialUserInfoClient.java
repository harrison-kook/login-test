package kr.co.tororang.auth;

import java.util.List;
import java.util.Map;

import org.springframework.core.env.Environment;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

/**
 * 공급자 경계: 공급자 토큰으로 사용자 정보를 조회한다(공급자 사용자 정보 엔드포인트 호출).
 * SocialOAuth2UserService 의 delegate 로 쓴다. 테스트는 이 빈을 테스트 더블로 바꾼다.
 * local-fake 프로필이면 네트워크 없이 고정 가짜 사용자를 준다(결정 20261218-auth-logout-relogin-fake 8~10).
 */
@Component
public class SocialUserInfoClient implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    /** 공급자 사용자 정보 응답 오류(→ PROVIDER_ERROR) */
    static final String INVALID_USER_INFO_RESPONSE = "invalid_user_info_response";

    /** local-fake 가짜 사용자: 공급자 사용자 ID local-fake-1, 닉네임 '로컬 사용자', 이메일 없음 */
    static final String FAKE_USER_ID = "local-fake-1";
    static final String FAKE_NICKNAME = "로컬 사용자";

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final boolean localFake;

    /** 공급자 호출에 시간 제한(app.oauth.http.*)을 둔다. 결정 20261218-auth-provider-timeout. */
    public SocialUserInfoClient(Environment environment, SocialOAuthHttpProperties httpProperties) {
        this.localFake = environment.matchesProfiles(SecurityConfig.LOCAL_FAKE_PROFILE);
        DefaultOAuth2UserService service = new DefaultOAuth2UserService();
        service.setRestOperations(SocialOAuthHttpClients.userInfoRestTemplate(httpProperties));
        this.delegate = service;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        if (localFake) {
            return fakeUser();
        }
        try {
            return delegate.loadUser(userRequest);
        } catch (RuntimeException e) {
            // 통신 오류·시간 초과·응답 오류·응답에 id 가 없어 사용자를 만들 수 없는 경우 모두 공급자 응답 오류로 본다.
            // 설명에는 공급자 응답을 담지 않는다(로그·화면에 새지 않게).
            throw new OAuth2AuthenticationException(new OAuth2Error(INVALID_USER_INFO_RESPONSE), e);
        }
    }

    /** 카카오 /v2/user/me 와 같은 모양 */
    private static OAuth2User fakeUser() {
        Map<String, Object> attributes = Map.of(
                "id", FAKE_USER_ID,
                "kakao_account", Map.of("profile", Map.of("nickname", FAKE_NICKNAME)));
        return new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OAUTH2_USER")), attributes, "id");
    }
}
