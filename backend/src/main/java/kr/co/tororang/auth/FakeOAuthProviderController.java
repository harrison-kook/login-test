package kr.co.tororang.auth;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 로컬 개발용 가짜 공급자 인가 화면(local-fake 프로필에서만). 결정 20261218-auth-oauth-flow.
 * 받은 redirect_uri 로 code 와 state 를 붙여 돌려보낸다.
 */
@Profile("local-fake")
@RestController
public class FakeOAuthProviderController {

    @GetMapping("/api/fake-oauth/authorize")
    public ResponseEntity<Void> authorize(@RequestParam("redirect_uri") String redirectUri,
            @RequestParam("state") String state) {
        throw new UnsupportedOperationException("구현 전");
    }
}
