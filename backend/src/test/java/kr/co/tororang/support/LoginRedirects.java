package kr.co.tororang.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;

import kr.co.tororang.auth.SocialLoginErrorCode;

/**
 * 로그인 결과 이동 규칙(결정 20261218-auth-oauth-flow, 20261218-auth-screens-errors,
 * 20261218-auth-login-hardening)을 한 곳에서 확인한다.
 * 성공은 /, 실패는 /login?error=&lt;코드&gt;. 이동 주소는 상대 경로이거나 요청 Host 와 같은 호스트다(결정 3번).
 */
public final class LoginRedirects {

    private LoginRedirects() {
    }

    public static void assertLoginError(String location, SocialLoginErrorCode code) {
        assertThat(location).as("이동 주소(Location)").isNotNull();
        URI uri = URI.create(location);
        assertThat(uri.getPath()).as("이동 경로").isEqualTo("/login");
        assertThat(queryParams(location)).as("이동 쿼리").containsExactly(Map.entry("error", code.name()));
    }

    /** 3xx 이고 Location 이 /login?error=&lt;코드&gt;, 상대 경로이거나 요청 Host 와 같은 호스트 */
    public static ResultMatcher redirectsToLoginError(SocialLoginErrorCode code) {
        return result -> {
            assertThat(result.getResponse().getStatus()).as("응답 상태").isBetween(300, 399);
            String location = result.getResponse().getHeader("Location");
            assertLoginError(location, code);
            assertRelativeOrSameHost(location, requestHost(result));
        };
    }

    /** 로그인 성공: 3xx 이고 Location 이 / (쿼리 없음), 상대 경로이거나 요청 Host 와 같은 호스트 */
    public static ResultMatcher redirectsToHome() {
        return result -> {
            assertThat(result.getResponse().getStatus()).as("응답 상태").isBetween(300, 399);
            String location = result.getResponse().getHeader("Location");
            assertThat(location).as("이동 주소(Location)").isNotNull();
            URI uri = URI.create(location);
            assertThat(uri.getPath()).as("이동 경로").isEqualTo("/");
            assertThat(uri.getRawQuery()).as("이동 쿼리").isNull();
            assertRelativeOrSameHost(location, requestHost(result));
        };
    }

    /**
     * 요청 Host(호스트[:포트]). 요청에 Host 헤더가 있으면 그 값, 없으면 serverName 에
     * 요청 scheme 의 기본 포트(http 80, https 443)가 아닐 때만 :port 를 붙인다.
     */
    static String requestHost(MvcResult result) {
        MockHttpServletRequest request = result.getRequest();
        String hostHeader = request.getHeader(HttpHeaders.HOST);
        if (hostHeader != null && !hostHeader.isBlank()) {
            return hostHeader.trim();
        }
        int port = request.getServerPort();
        boolean defaultPort = port <= 0 || port == defaultPort(request.getScheme());
        return defaultPort ? request.getServerName() : request.getServerName() + ":" + port;
    }

    /**
     * 이동 주소가 상대 경로이거나, 절대 주소(또는 //호스트)면 호스트와 포트가 요청 Host 와 같다.
     * 호스트는 대소문자를 구분하지 않고, 포트를 적지 않았으면 이동 주소 scheme 의 기본 포트로 본다
     * (예: 요청 Host localhost 와 http://localhost:80/ 은 같다).
     */
    public static void assertRelativeOrSameHost(String location, String requestHost) {
        assertThat(location).as("이동 주소(Location)").isNotNull();
        URI uri = URI.create(location);
        if (!uri.isAbsolute() && uri.getRawAuthority() == null) {
            return;
        }
        assertThat(uri.getHost()).as("이동 주소의 호스트(%s)", location).isNotNull();
        assertThat(uri.getRawUserInfo()).as("이동 주소의 사용자 정보(%s)", location).isNull();
        String scheme = uri.getScheme() == null ? "http" : uri.getScheme();
        URI expected = URI.create(scheme + "://" + requestHost);
        assertThat(uri.getHost().toLowerCase(Locale.ROOT)).as("이동 주소의 호스트(%s)", location)
                .isEqualTo(expected.getHost() == null ? null : expected.getHost().toLowerCase(Locale.ROOT));
        assertThat(effectivePort(uri.getPort(), scheme)).as("이동 주소의 포트(%s)", location)
                .isEqualTo(effectivePort(expected.getPort(), scheme));
    }

    private static int effectivePort(int port, String scheme) {
        return port > 0 ? port : defaultPort(scheme);
    }

    private static int defaultPort(String scheme) {
        return "https".equalsIgnoreCase(scheme) ? 443 : 80;
    }

    /** 쿼리 파라미터(디코드한 값). 같은 이름이 여러 번이면 첫 값. */
    public static Map<String, String> queryParams(String location) {
        Map<String, String> params = new LinkedHashMap<>();
        String rawQuery = URI.create(location).getRawQuery();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            String name = decode(eq < 0 ? pair : pair.substring(0, eq));
            String value = eq < 0 ? "" : decode(pair.substring(eq + 1));
            params.putIfAbsent(name, value);
        }
        return params;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
