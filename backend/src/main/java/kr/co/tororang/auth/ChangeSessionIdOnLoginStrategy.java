package kr.co.tororang.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 세션 고정 방지: 로그인 성공 때 세션이 있으면 늘 세션 ID 를 바꾼다(첫 로그인·재로그인 모두, 결정 20261218-auth-login-hardening 2).
 * Spring 기본 전략(ChangeSessionIdAuthenticationStrategy)은 요청이 가져온 세션 ID 가 유효할 때만 바꾸는데,
 * 간편로그인 콜백은 로그인 시작 때 만든 세션(인가 요청 보관)으로 오므로 이 전략과 결과가 같고, 조건 없이 바꾼다.
 */
class ChangeSessionIdOnLoginStrategy implements SessionAuthenticationStrategy {

    @Override
    public void onAuthentication(Authentication authentication, HttpServletRequest request,
            HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
    }
}
