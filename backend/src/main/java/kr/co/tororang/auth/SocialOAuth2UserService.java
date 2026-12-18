package kr.co.tororang.auth;

import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;

import kr.co.tororang.member.Member;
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
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        OAuthProvider provider = OAuthProvider.fromRegistrationId(registrationId)
                .orElseThrow(() -> new SocialLoginException(SocialLoginErrorCode.UNKNOWN));
        if (provider != OAuthProvider.KAKAO) {
            // 1차는 카카오만 연동한다(결정 20261218-auth-scope-member). 네이버 매핑은 2차(AU1.1).
            throw new SocialLoginException(SocialLoginErrorCode.UNKNOWN);
        }
        OAuth2User providerUser = delegate.loadUser(userRequest);
        SocialProfile profile = kakaoProfileMapper.map(providerUser.getAttributes());
        Member member = memberService.loginOrRegister(profile);
        return new SocialLoginPrincipal(member.getId(), member.getNickname(), member.getEmail(), provider);
    }
}
