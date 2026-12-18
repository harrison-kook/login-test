package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.TestKakao;

/**
 * 공급자 호출 시간 제한(결정 20261218-auth-provider-timeout)이 토큰 호출(SocialAccessTokenResponseClient)과
 * 사용자 정보 호출(SocialUserInfoClient)에 실제로 적용되는지 본다. 기본 프로필(local-fake 아님).
 * 공급자 자리에는 연결은 받지만 응답하지 않는 로컬 소켓(JDK ServerSocket)을 둔다. 실제 공급자에 붙지 않는다.
 * app.oauth.http.read-timeout 을 300ms 로 주고, 기본값(10초)보다 훨씬 짧은 5초 안에 공급자 오류로 끝나야 한다.
 * 오류는 Spring 표준 코드(토큰 invalid_token_response, 사용자 정보 invalid_user_info_response)로,
 * 결정 20261218-auth-screens-errors 대로 PROVIDER_ERROR 가 된다(SocialLoginErrorCodeTest).
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY,
        "app.oauth.http.read-timeout=300ms" })
class ProviderReadTimeoutTest extends IntegrationTestSupport {

    private static final Duration LIMIT = Duration.ofSeconds(5);

    @Autowired
    SocialAccessTokenResponseClient tokenClient;

    @Autowired
    SocialUserInfoClient userInfoClient;

    private ServerSocket silentServer;
    private final List<Socket> accepted = new CopyOnWriteArrayList<>();

    /** 연결은 받고 요청은 읽지도 답하지도 않는 서버 */
    @BeforeEach
    void startSilentServer() throws IOException {
        silentServer = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        Thread acceptor = new Thread(() -> {
            while (!silentServer.isClosed()) {
                try {
                    accepted.add(silentServer.accept());
                } catch (IOException closed) {
                    return;
                }
            }
        }, "silent-provider");
        acceptor.setDaemon(true);
        acceptor.start();
    }

    @AfterEach
    void stopSilentServer() throws IOException {
        silentServer.close();
        for (Socket socket : accepted) {
            socket.close();
        }
    }

    private String silentUri(String path) {
        return "http://127.0.0.1:" + silentServer.getLocalPort() + path;
    }

    /** 카카오 설정과 같되 토큰·사용자 정보 주소만 응답하지 않는 로컬 소켓. 비밀값이 없으므로 인증 방식 none(결정 login-hardening 5). */
    private ClientRegistration silentKakao() {
        return ClientRegistration.withRegistrationId("kakao")
                .clientId(TestKakao.CLIENT_ID)
                .clientAuthenticationMethod(ClientAuthenticationMethod.NONE)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(TestKakao.DEFAULT_REDIRECT_URI)
                .scope("profile_nickname", "account_email")
                .authorizationUri(TestKakao.AUTHORIZATION_URI)
                .tokenUri(silentUri("/oauth/token"))
                .userInfoUri(silentUri("/v2/user/me"))
                .userNameAttributeName("id")
                .build();
    }

    private OAuth2AuthorizationCodeGrantRequest grantRequest(ClientRegistration registration) {
        OAuth2AuthorizationRequest authorizationRequest = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri(registration.getProviderDetails().getAuthorizationUri())
                .clientId(registration.getClientId())
                .redirectUri(registration.getRedirectUri())
                .state("timeout-state")
                .build();
        OAuth2AuthorizationResponse authorizationResponse = OAuth2AuthorizationResponse.success("fake-code-timeout")
                .redirectUri(registration.getRedirectUri())
                .state("timeout-state")
                .build();
        return new OAuth2AuthorizationCodeGrantRequest(registration,
                new OAuth2AuthorizationExchange(authorizationRequest, authorizationResponse));
    }

    private OAuth2UserRequest userRequest(ClientRegistration registration) {
        OAuth2AccessToken token = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                TestKakao.ACCESS_TOKEN_VALUE, Instant.now(), Instant.now().plusSeconds(3600));
        return new OAuth2UserRequest(registration, token);
    }

    // 오류·경계: 토큰 호출이 응답 대기 시간을 넘김
    @Test
    void 토큰_호출이_응답하지_않으면_설정한_시간_안에_invalid_token_response_로_끝난다() {
        ClientRegistration registration = silentKakao();

        Throwable thrown = assertTimeoutPreemptively(LIMIT,
                () -> catchThrowable(() -> tokenClient.getTokenResponse(grantRequest(registration))),
                "app.oauth.http.read-timeout(300ms) 안에 끝나야 한다");

        assertThat(thrown).as("토큰 호출 시간 초과 예외").isInstanceOf(OAuth2AuthorizationException.class);
        assertThat(((OAuth2AuthorizationException) thrown).getError().getErrorCode())
                .as("오류 코드").isEqualTo("invalid_token_response");
    }

    // 오류·경계: 사용자 정보 호출이 응답 대기 시간을 넘김
    @Test
    void 사용자_정보_호출이_응답하지_않으면_설정한_시간_안에_invalid_user_info_response_로_끝난다() {
        ClientRegistration registration = silentKakao();

        Throwable thrown = assertTimeoutPreemptively(LIMIT,
                () -> catchThrowable(() -> userInfoClient.loadUser(userRequest(registration))),
                "app.oauth.http.read-timeout(300ms) 안에 끝나야 한다");

        assertThat(thrown).as("사용자 정보 호출 시간 초과 예외").isInstanceOf(OAuth2AuthenticationException.class);
        assertThat(((OAuth2AuthenticationException) thrown).getError().getErrorCode())
                .as("오류 코드").isEqualTo("invalid_user_info_response");
    }
}
