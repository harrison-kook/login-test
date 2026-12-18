package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import kr.co.tororang.support.LoginRedirects;

/**
 * 로그인 실패 → /login?error=&lt;코드&gt;, 로그에는 provider 와 오류 코드만
 * (결정 20261218-auth-screens-errors). 닉네임·이메일·공급자 사용자 ID·토큰·code·state 값은 남기지 않는다.
 */
@ExtendWith(OutputCaptureExtension.class)
class SocialLoginFailureHandlerTest {

    private static final String CODE_VALUE = "code-value-must-not-be-logged";
    private static final String STATE_VALUE = "state-value-must-not-be-logged";

    private final SocialLoginFailureHandler handler = new SocialLoginFailureHandler();

    private static MockHttpServletRequest kakaoCallback() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/oauth2/callback/kakao");
        request.setParameter("code", CODE_VALUE);
        request.setParameter("state", STATE_VALUE);
        return request;
    }

    @Test
    void 필수_항목이_없으면_로그인_화면으로_MISSING_REQUIRED_ATTRIBUTE() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(kakaoCallback(), response,
                new SocialLoginException(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        LoginRedirects.assertLoginError(response.getRedirectedUrl(), SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
    }

    @Test
    void 공급자_사용자_정보_응답_오류면_로그인_화면으로_PROVIDER_ERROR() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(kakaoCallback(), response,
                new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info_response")));

        LoginRedirects.assertLoginError(response.getRedirectedUrl(), SocialLoginErrorCode.PROVIDER_ERROR);
    }

    @Test
    void 알_수_없는_실패면_로그인_화면으로_UNKNOWN() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(kakaoCallback(), response,
                new OAuth2AuthenticationException(new OAuth2Error("some_unexpected_error")));

        LoginRedirects.assertLoginError(response.getRedirectedUrl(), SocialLoginErrorCode.UNKNOWN);
    }

    @Test
    void 실패_로그에는_provider_와_오류_코드가_있고_개인정보_토큰_code_state_값은_없다(CapturedOutput output)
            throws Exception {
        String sensitive = "nick=개인닉네임 email=private@example.com id=4000000777 token=leaked-token-value";

        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info_response", sensitive, null)));

        assertThat(output.getAll()).contains("kakao").contains("PROVIDER_ERROR");
        assertThat(output.getAll())
                .doesNotContain(CODE_VALUE)
                .doesNotContain(STATE_VALUE)
                .doesNotContain("개인닉네임")
                .doesNotContain("private@example.com")
                .doesNotContain("4000000777")
                .doesNotContain("leaked-token-value");
    }
}
