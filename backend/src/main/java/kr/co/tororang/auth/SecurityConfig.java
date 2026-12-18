package kr.co.tororang.auth;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.savedrequest.NullRequestCache;

import jakarta.servlet.DispatcherType;
import kr.co.tororang.member.MemberService;

/**
 * 간편로그인 보안 설정(결정 20261218-auth-oauth-flow, -session, -screens-errors, -login-hardening,
 * -logout-relogin-fake, -api-docs-profile).
 */
@Configuration
public class SecurityConfig {

    public static final String LOCAL_PROFILE = "local";
    public static final String LOCAL_FAKE_PROFILE = "local-fake";

    static final String AUTHORIZATION_BASE_URI = "/api/auth/oauth2/authorization";
    static final String CALLBACK_BASE_URI = "/api/auth/oauth2/callback";
    static final String LOGOUT_URI = "/api/auth/logout";

    private static final String[] API_DOCS_PATHS = {
            "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui.html", "/swagger-ui/**" };

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(SocialOAuthProperties properties,
            Environment environment) {
        boolean localFake = environment.matchesProfiles(LOCAL_FAKE_PROFILE);
        if (localFake) {
            // 결정 20261218-auth-a11y-and-review-nits 6
            log.warn("local-fake 프로필: 가짜 공급자 사용 중, 운영 금지");
        }
        List<ClientRegistration> registrations = SocialClientRegistrations.build(properties, localFake);
        boolean kakaoOn = registrations.stream()
                .anyMatch(r -> OAuthProvider.KAKAO.registrationId().equals(r.getRegistrationId()));
        if (!kakaoOn) {
            // 값은 남기지 않는다. 공급자와 비어 있는 환경변수 이름만.
            log.warn("간편로그인 공급자 kakao 로그인이 꺼졌다: 환경변수 KAKAO_CLIENT_ID 가 비어 있다");
        }
        return new SocialClientRegistrationRepository(registrations);
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, Environment environment,
            ClientRegistrationRepository clientRegistrationRepository,
            SocialAccessTokenResponseClient socialAccessTokenResponseClient,
            SocialUserInfoClient socialUserInfoClient, MemberService memberService) throws Exception {
        boolean localFake = environment.matchesProfiles(LOCAL_FAKE_PROFILE);
        boolean apiDocs = environment.matchesProfiles(LOCAL_PROFILE, LOCAL_FAKE_PROFILE);

        SocialOAuth2UserService socialOAuth2UserService =
                new SocialOAuth2UserService(socialUserInfoClient, new KakaoProfileMapper(), memberService);
        SocialLoginFailureHandler failureHandler = new SocialLoginFailureHandler();
        // 성공 뒤 이동은 늘 / (저장된 요청·쿼리로 보내지 않는다. 결정 20261218-auth-login-hardening 1)
        SimpleUrlAuthenticationSuccessHandler successHandler = new SimpleUrlAuthenticationSuccessHandler("/");
        successHandler.setAlwaysUseDefaultTargetUrl(true);

        http
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    auth.requestMatchers("/api/health").permitAll();
                    auth.requestMatchers(AUTHORIZATION_BASE_URI + "/**", CALLBACK_BASE_URI + "/**").permitAll();
                    if (localFake) {
                        auth.requestMatchers("/api/fake-oauth/**").permitAll();
                    }
                    if (apiDocs) {
                        auth.requestMatchers(API_DOCS_PATHS).permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                // 미로그인 API 는 로그인 화면으로 보내지 않고 401
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // 로그인 전 요청을 세션에 저장하지 않는다
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                // XSRF-TOKEN 쿠키(HttpOnly 아님) → X-XSRF-TOKEN 헤더 원값. CookieCsrfTokenRepository.withHttpOnlyFalse() + SPA 처리기
                .csrf(csrf -> csrf.spa())
                // 세션 고정 방지: 로그인 성공 때 세션 ID 를 바꾼다(결정 20261218-auth-login-hardening 2)
                .sessionManagement(session -> session.sessionAuthenticationStrategy(new ChangeSessionIdOnLoginStrategy()))
                .oauth2Login(login -> login
                        .loginPage("/login")
                        .clientRegistrationRepository(clientRegistrationRepository)
                        .authorizedClientRepository(new NoStoreAuthorizedClientRepository())
                        .authorizationEndpoint(a -> a.baseUri(AUTHORIZATION_BASE_URI))
                        .redirectionEndpoint(r -> r.baseUri(CALLBACK_BASE_URI + "/*"))
                        .tokenEndpoint(t -> t.accessTokenResponseClient(socialAccessTokenResponseClient))
                        .userInfoEndpoint(u -> u.userService(socialOAuth2UserService))
                        .successHandler(successHandler)
                        .failureHandler(failureHandler))
                .addFilterBefore(new SocialProviderPathFilter(clientRegistrationRepository, failureHandler),
                        OAuth2AuthorizationRequestRedirectFilter.class)
                // 로그아웃: CSRF 토큰이 있는 POST, 우리 세션만 끝내고 세션 쿠키를 지운 뒤 204
                // (결정 20261218-auth-session, -logout-relogin-fake, -a11y-and-review-nits 5)
                .logout(logout -> logout
                        .logoutUrl(LOGOUT_URI)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));
        return http.build();
    }
}
