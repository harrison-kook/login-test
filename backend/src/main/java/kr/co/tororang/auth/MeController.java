package kr.co.tororang.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 회원 정보. 미로그인은 401(보안 설정). */
@RestController
public class MeController {

    @GetMapping("/api/me")
    public MeResponse me(@AuthenticationPrincipal SocialLoginPrincipal principal) {
        return new MeResponse(principal.memberId(), principal.nickname(), principal.email());
    }
}
