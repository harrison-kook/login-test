package kr.co.tororang.support;

import java.util.List;

import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import kr.co.tororang.auth.OAuthProvider;
import kr.co.tororang.auth.SocialLoginPrincipal;

/**
 * 간편로그인으로 로그인한 상태의 서버 세션(결정 20261218-auth-session).
 * 실제 공급자 로그인은 네트워크가 필요해 테스트에서 하지 않으므로, 로그인 결과(인증)를 세션에 둔 상태를 만든다.
 */
public final class LoginSessions {

    private LoginSessions() {
    }

    public static MockHttpSession loggedIn(long memberId, String nickname, String email) {
        SocialLoginPrincipal principal = new SocialLoginPrincipal(memberId, nickname, email, OAuthProvider.KAKAO);
        OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(principal,
                List.of(new SimpleGrantedAuthority("ROLE_USER")), OAuthProvider.KAKAO.registrationId());
        SecurityContext context = new SecurityContextImpl(authentication);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
