package kr.co.tororang.auth;

import java.io.IOException;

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

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {
        throw new UnsupportedOperationException("구현 전");
    }
}
