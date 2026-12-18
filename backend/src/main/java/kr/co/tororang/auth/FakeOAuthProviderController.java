package kr.co.tororang.auth;

import java.net.URI;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 로컬 개발용 가짜 공급자 인가 화면(local-fake 프로필에서만). 결정 20261218-auth-oauth-flow.
 * 받은 redirect_uri 로 code 와 state 를 붙여 돌려보낸다.
 * redirect_uri 가 설정된 카카오 콜백 URI 와 정확히 같지 않으면 400 이고 보내지 않는다(결정 20261218-auth-login-hardening 6).
 */
@Profile(SecurityConfig.LOCAL_FAKE_PROFILE)
@RestController
public class FakeOAuthProviderController {

    private final SocialOAuthProperties properties;

    public FakeOAuthProviderController(SocialOAuthProperties properties) {
        this.properties = properties;
    }

    @GetMapping(SocialClientRegistrations.FAKE_AUTHORIZATION_PATH)
    public ResponseEntity<Void> authorize(@RequestParam("redirect_uri") String redirectUri,
            @RequestParam("state") String state) {
        String configured = properties.kakao() == null ? null : properties.kakao().redirectUri();
        if (configured == null || !configured.equals(redirectUri)) {
            return ResponseEntity.badRequest().build();
        }
        URI callback = UriComponentsBuilder.fromUriString(configured)
                .queryParam("code", "{code}")
                .queryParam("state", "{state}")
                .encode()
                .buildAndExpand("local-fake-" + UUID.randomUUID(), state)
                .toUri();
        return ResponseEntity.status(302).location(callback).build();
    }
}
