package kr.co.tororang.auth;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인 시작·콜백 경로의 {provider} 가 켜진 공급자가 아니면 OAuth2 처리 전에 끝낸다(결정 20261218-auth-login-hardening 4,
 * 20261218-auth-oauth-flow).
 * <ul>
 * <li>1차에 설정된 공급자(카카오)인데 키가 비어 꺼졌으면 /login?error=PROVIDER_DISABLED</li>
 * <li>설정되지 않은 공급자(1차의 naver, 모르는 이름)는 404. 로그인 화면으로 보내지 않는다.</li>
 * </ul>
 * 서블릿 필터로 자동 등록되지 않게 빈으로 두지 않는다(보안 필터 체인에만 넣는다).
 */
class SocialProviderPathFilter extends OncePerRequestFilter {

    private final ClientRegistrationRepository clientRegistrationRepository;
    private final SocialLoginFailureHandler failureHandler;

    SocialProviderPathFilter(ClientRegistrationRepository clientRegistrationRepository,
            SocialLoginFailureHandler failureHandler) {
        this.clientRegistrationRepository = clientRegistrationRepository;
        this.failureHandler = failureHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String registrationId = registrationIdOf(request);
        if (registrationId == null || clientRegistrationRepository.findByRegistrationId(registrationId) != null) {
            chain.doFilter(request, response);
            return;
        }
        boolean supportedButDisabled = OAuthProvider.fromRegistrationId(registrationId)
                .filter(SocialClientRegistrations.SUPPORTED::contains)
                .isPresent();
        if (supportedButDisabled) {
            failureHandler.onAuthenticationFailure(request, response,
                    new SocialLoginException(SocialLoginErrorCode.PROVIDER_DISABLED));
            return;
        }
        response.sendError(HttpStatus.NOT_FOUND.value());
    }

    /** 로그인 시작·콜백 경로면 {provider} 조각, 아니면 null */
    private static String registrationIdOf(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        for (String base : new String[] { SecurityConfig.AUTHORIZATION_BASE_URI + "/",
                SecurityConfig.CALLBACK_BASE_URI + "/" }) {
            if (path.startsWith(base)) {
                String rest = path.substring(base.length());
                return rest.isEmpty() || rest.contains("/") ? null : rest;
            }
        }
        return null;
    }
}
