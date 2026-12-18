package kr.co.tororang.auth;

import java.util.Collection;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

/** 로그인한 회원(세션에 둔다). 공급자 토큰은 담지 않는다. */
public record SocialLoginPrincipal(Long memberId, String nickname, String email, OAuthProvider provider)
        implements OAuth2User {

    @Override
    public Map<String, Object> getAttributes() {
        throw new UnsupportedOperationException("구현 전");
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        throw new UnsupportedOperationException("구현 전");
    }

    /** 회원 ID 문자열 */
    @Override
    public String getName() {
        throw new UnsupportedOperationException("구현 전");
    }
}
