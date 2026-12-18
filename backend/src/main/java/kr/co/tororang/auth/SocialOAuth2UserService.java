package kr.co.tororang.auth;

import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;

import kr.co.tororang.member.MemberService;

/**
 * 공급자 사용자 정보를 받아 회원으로 로그인(없으면 자동 가입)시킨다.
 * delegate 가 공급자 경계다(사용자 정보 조회). 테스트는 delegate 를 테스트 더블로 바꾼다.
 */
public class SocialOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate;
    private final KakaoProfileMapper kakaoProfileMapper;
    private final MemberService memberService;

    public SocialOAuth2UserService(OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate,
            KakaoProfileMapper kakaoProfileMapper, MemberService memberService) {
        this.delegate = delegate;
        this.kakaoProfileMapper = kakaoProfileMapper;
        this.memberService = memberService;
    }

    /** @return SocialLoginPrincipal */
    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        throw new UnsupportedOperationException("구현 전");
    }
}
