package kr.co.tororang.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.test.web.servlet.ResultMatcher;

import kr.co.tororang.auth.SocialLoginErrorCode;

/**
 * 로그인 결과 이동 규칙(결정 20261218-auth-oauth-flow, 20261218-auth-screens-errors)을 한 곳에서 확인한다.
 * 실패는 /login?error=&lt;코드&gt;. 주소의 호스트 부분은 정하지 않았으므로 경로와 쿼리만 본다.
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

    /** 3xx 이고 Location 이 /login?error=&lt;코드&gt; */
    public static ResultMatcher redirectsToLoginError(SocialLoginErrorCode code) {
        return result -> {
            assertThat(result.getResponse().getStatus()).as("응답 상태").isBetween(300, 399);
            assertLoginError(result.getResponse().getHeader("Location"), code);
        };
    }

    /** 로그인 성공: 3xx 이고 Location 이 / (쿼리 없음) */
    public static ResultMatcher redirectsToHome() {
        return result -> {
            assertThat(result.getResponse().getStatus()).as("응답 상태").isBetween(300, 399);
            String location = result.getResponse().getHeader("Location");
            assertThat(location).as("이동 주소(Location)").isNotNull();
            URI uri = URI.create(location);
            assertThat(uri.getPath()).as("이동 경로").isEqualTo("/");
            assertThat(uri.getRawQuery()).as("이동 쿼리").isNull();
        };
    }

    /** 이동 주소가 상대 경로이거나, 절대 주소면 호스트(포트 포함)가 요청 Host 와 같다. */
    public static void assertRelativeOrSameHost(String location, String requestHost) {
        assertThat(location).as("이동 주소(Location)").isNotNull();
        URI uri = URI.create(location);
        if (uri.isAbsolute() || uri.getRawAuthority() != null) {
            assertThat(uri.getRawAuthority()).as("이동 주소의 호스트").isEqualTo(requestHost);
        }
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
