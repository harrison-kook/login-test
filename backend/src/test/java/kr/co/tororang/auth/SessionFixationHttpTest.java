package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.endpoint.OAuth2AccessTokenResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LoginRedirects;
import kr.co.tororang.support.TestKakao;

/**
 * 첫 로그인 세션 고정 방지(결정 20261218-auth-screens-errors 경계, 20261218-auth-login-hardening).
 * 로그인 성공 뒤 세션 ID 가 로그인 시작 때와 다르고, 옛 세션 ID(쿠키)로는 로그인 상태가 아니다.
 * 세션 쿠키를 실제 서블릿 컨테이너가 다루므로 임의 포트로 띄워 로컬 HTTP 로 본다. 공급자 경계는 테스트 더블이다.
 * 공급자 사용자 ID 는 이 클래스 전용(94xxxx).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
class SessionFixationHttpTest extends IntegrationTestSupport {

    @Autowired
    Environment environment;

    @MockitoBean
    SocialAccessTokenResponseClient tokenClient;

    @MockitoBean
    SocialUserInfoClient userInfoClient;

    private final HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();

    private String base() {
        return "http://localhost:" + environment.getProperty("local.server.port");
    }

    private HttpResponse<String> get(String path, String sessionId) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base() + path)).GET();
        if (sessionId != null) {
            builder.header("Cookie", "JSESSIONID=" + sessionId);
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Optional<String> sessionIdOf(HttpResponse<?> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("JSESSIONID="))
                .map(c -> c.substring("JSESSIONID=".length(), c.indexOf(';') < 0 ? c.length() : c.indexOf(';')))
                .findFirst();
    }

    @Test
    void 첫_로그인_뒤_세션_ID_가_바뀌고_옛_세션_ID_로는_내_정보를_볼_수_없다() throws Exception {
        when(tokenClient.getTokenResponse(any())).thenReturn(
                OAuth2AccessTokenResponse.withToken(TestKakao.ACCESS_TOKEN_VALUE)
                        .tokenType(OAuth2AccessToken.TokenType.BEARER).expiresIn(3600).build());
        when(userInfoClient.loadUser(any())).thenReturn(
                TestKakao.providerUser(TestKakao.attributes(940001L, "고정방지회원", null)));

        HttpResponse<String> start = get("/api/auth/oauth2/authorization/kakao", null);
        String startSessionId = sessionIdOf(start).orElseThrow(() -> new AssertionError("로그인 시작 세션 쿠키 없음"));
        String state = LoginRedirects.queryParams(start.headers().firstValue("Location").orElseThrow()).get("state");

        HttpResponse<String> callback = get("/api/auth/oauth2/callback/kakao?code=fake-code-940001&state="
                + URLEncoder.encode(state, StandardCharsets.UTF_8), startSessionId);

        assertThat(callback.statusCode()).as("콜백 응답 상태").isBetween(300, 399);
        assertThat(URI.create(callback.headers().firstValue("Location").orElseThrow()).getPath()).isEqualTo("/");
        String loginSessionId = sessionIdOf(callback).orElseThrow(() -> new AssertionError("로그인 뒤 새 세션 쿠키 없음"));
        assertThat(loginSessionId).isNotEqualTo(startSessionId);
        assertThat(get("/api/me", loginSessionId).statusCode()).as("새 세션으로 내 정보").isEqualTo(200);
        assertThat(get("/api/me", startSessionId).statusCode()).as("옛 세션으로 내 정보").isEqualTo(401);
    }
}
