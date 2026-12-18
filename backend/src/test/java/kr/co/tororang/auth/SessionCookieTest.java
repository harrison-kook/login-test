package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import kr.co.tororang.support.IntegrationTestSupport;

/**
 * 세션 쿠키는 HttpOnly·Secure·SameSite=Lax(결정 20261218-auth-session).
 * 실제 서블릿 컨테이너가 쿠키를 쓰므로 임의 포트로 띄워 로컬 HTTP 로 확인한다.
 * 세션은 로그인 시작 때 생긴다(인가 요청을 서버 세션에 둔다)고 보고 그 응답의 세션 쿠키를 본다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
class SessionCookieTest extends IntegrationTestSupport {

    @Autowired
    Environment environment;

    @Test
    void 세션_쿠키는_HttpOnly_Secure_SameSite_Lax() throws Exception {
        String port = environment.getProperty("local.server.port");
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();
        HttpRequest request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/auth/oauth2/authorization/kakao")).GET().build();

        HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());

        List<String> sessionCookies = response.headers().allValues("Set-Cookie").stream()
                .filter(c -> c.startsWith("JSESSIONID="))
                .toList();
        assertThat(sessionCookies).as("세션 쿠키").hasSize(1);
        String cookie = sessionCookies.getFirst().toLowerCase();
        assertThat(cookie).contains("httponly").contains("secure").contains("samesite=lax");
    }
}
