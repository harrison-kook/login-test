package kr.co.tororang.auth;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

/** 로그인한 회원(세션에 둔다). 공급자 토큰은 담지 않는다. */
public record SocialLoginPrincipal(Long memberId, String nickname, String email, OAuthProvider provider)
        implements OAuth2User {

    private static final List<GrantedAuthority> AUTHORITIES = List.of(new SimpleGrantedAuthority("ROLE_USER"));

    /** 회원 정보만 담는다(공급자 응답 속성·토큰은 담지 않는다). email 은 없으면 null. */
    @Override
    public Map<String, Object> getAttributes() {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("memberId", memberId);
        attributes.put("nickname", nickname);
        attributes.put("email", email);
        attributes.put("provider", provider == null ? null : provider.registrationId());
        return Collections.unmodifiableMap(attributes);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return AUTHORITIES;
    }

    /** 회원 ID 문자열 */
    @Override
    public String getName() {
        return String.valueOf(memberId);
    }
}
