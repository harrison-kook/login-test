package kr.co.tororang.auth;

import java.io.IOException;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 실패를 /login?error=&lt;SocialLoginErrorCode&gt; 로 돌려보낸다.
 * 로그에는 provider 와 오류 코드(결정 20261218-auth-screens-errors), OAuth2 오류 코드와 예외 클래스 단순 이름을
 * 남긴다(결정 20261218-auth-login-failure-log). OAuth2 오류 코드는 영문자·숫자·_·.·- 로 된 64자 이하만 그대로,
 * 아니면 invalid, SocialLoginException(OAuth2AuthenticationException 을 상속해도)이거나 OAuth2 예외가 아니거나
 * 오류가 없으면 - 로 남긴다.
 * 예외 메시지·오류 설명·오류 URI·요청 값은 남기지 않는다.
 */
public class SocialLoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(SocialLoginFailureHandler.class);

    /** 로그에 그대로 남겨도 되는 OAuth2 오류 코드 형식(결정 20261218-auth-login-failure-log) */
    private static final Pattern SAFE_OAUTH2_ERROR_CODE = Pattern.compile("^[A-Za-z0-9_.-]{1,64}$");

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {
        SocialLoginErrorCode code = SocialLoginErrorCode.from(exception);
        // 예외 메시지·오류 설명·오류 URI·요청 값(code, state)은 남기지 않는다.
        // provider 는 경로의 마지막 조각이 아는 공급자일 때만 남긴다.
        log.warn("간편로그인 실패 provider={} error={} oauth2Error={} exception={}", providerOf(request), code,
                oauth2ErrorOf(exception), exception.getClass().getSimpleName());
        // 상대 경로로 보낸다(다른 호스트로 보내지 않는다. 결정 20261218-auth-login-hardening).
        response.sendRedirect(request.getContextPath() + "/login?error=" + code.name());
    }

    private static String oauth2ErrorOf(AuthenticationException exception) {
        // SocialLoginException 은 OAuth2AuthenticationException 을 상속해도 우리 쪽 실패라 - 로 적는다
        // (결정 20261218-auth-login-failure-log).
        if (exception instanceof SocialLoginException) {
            return "-";
        }
        if (!(exception instanceof OAuth2AuthenticationException oauth2)) {
            return "-";
        }
        OAuth2Error error = oauth2.getError();
        if (error == null) {
            return "-";
        }
        String errorCode = error.getErrorCode();
        return errorCode != null && SAFE_OAUTH2_ERROR_CODE.matcher(errorCode).matches() ? errorCode : "invalid";
    }

    private static String providerOf(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String last = uri == null ? "" : uri.substring(uri.lastIndexOf('/') + 1);
        return OAuthProvider.fromRegistrationId(last).map(OAuthProvider::registrationId).orElse("unknown");
    }
}
