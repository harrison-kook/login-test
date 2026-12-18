package kr.co.tororang.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 로그인한 회원 정보. 미로그인은 401(보안 설정). */
@Tag(name = "회원", description = "간편로그인(AU1) 로그인 회원")
@RestController
public class MeController {

    @Operation(summary = "내 정보", description = "로그인한 회원의 ID·닉네임·이메일(없으면 null). 세션 쿠키로 인증한다.")
    @ApiResponse(responseCode = "200", description = "로그인 상태")
    @ApiResponse(responseCode = "401", description = "미로그인", content = @Content)
    @GetMapping("/api/me")
    public MeResponse me(@AuthenticationPrincipal SocialLoginPrincipal principal) {
        return new MeResponse(principal.memberId(), principal.nickname(), principal.email());
    }
}
