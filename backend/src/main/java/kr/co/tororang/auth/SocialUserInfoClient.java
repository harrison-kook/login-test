package kr.co.tororang.auth;

import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

/**
 * 공급자 경계: 공급자 토큰으로 사용자 정보를 조회한다(공급자 사용자 정보 엔드포인트 호출).
 * SocialOAuth2UserService 의 delegate 로 쓴다. 테스트는 이 빈을 테스트 더블로 바꾼다.
 */
@Component
public class SocialUserInfoClient implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        throw new UnsupportedOperationException("구현 전");
    }
}
