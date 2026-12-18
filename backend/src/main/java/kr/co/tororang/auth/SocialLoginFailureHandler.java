package kr.co.tororang.auth;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 실패를 /login?error=&lt;SocialLoginErrorCode&gt; 로 돌려보낸다.
 * 로그에는 provider 와 오류 코드만 남긴다(결정 20261218-auth-screens-errors).
 */
public class SocialLoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(SocialLoginFailureHandler.class);

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {
        SocialLoginErrorCode code = SocialLoginErrorCode.from(exception);
        // 예외 메시지·요청 값(code, state)은 남기지 않는다. provider 는 경로의 마지막 조각이 아는 공급자일 때만 남긴다.
        log.warn("간편로그인 실패 provider={} error={}", providerOf(request), code);
        // 상대 경로로 보낸다(다른 호스트로 보내지 않는다. 결정 20261218-auth-login-hardening).
        response.sendRedirect(request.getContextPath() + "/login?error=" + code.name());
    }

    private static String providerOf(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String last = uri == null ? "" : uri.substring(uri.lastIndexOf('/') + 1);
        return OAuthProvider.fromRegistrationId(last).map(OAuthProvider::registrationId).orElse("unknown");
    }
}
