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
 * 로그인 실패 → /login?error=&lt;코드&gt;, 로그에는 provider 와 오류 코드(결정 20261218-auth-screens-errors),
 * OAuth2 오류 코드(형식 밖이면 invalid)와 예외 클래스 단순 이름(결정 20261218-auth-login-failure-log).
 * 예외 메시지·오류 설명·오류 URI, 닉네임·이메일·공급자 사용자 ID·토큰·code·state 값은 남기지 않는다.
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

    // 결정 20261218-auth-login-failure-log: OAuth2 오류 코드와 예외 클래스 단순 이름도 남긴다.
    @Test
    void OAuth2_토큰_응답_오류면_로그에_provider_오류_코드_OAuth2_오류_코드_예외_클래스가_남는다(CapturedOutput output)
            throws Exception {
        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error("invalid_token_response")));

        assertThat(output.getAll())
                .contains("kakao")
                .contains("PROVIDER_ERROR")
                .contains("invalid_token_response")
                .contains("OAuth2AuthenticationException");
    }

    @Test
    void OAuth2_예외가_아닌_실패면_로그에_예외_클래스_SocialLoginException_이_남는다(CapturedOutput output)
            throws Exception {
        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new SocialLoginException(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        assertThat(output.getAll())
                .contains("kakao")
                .contains("MISSING_REQUIRED_ATTRIBUTE")
                .contains("SocialLoginException");
    }

    // 회귀 가드: OAuth2 예외가 아닌 실패는 oauth2Error=- 로 적는다(결정 20261218-auth-login-failure-log 로그 형식)
    @Test
    void OAuth2_예외가_아닌_실패면_로그에_oauth2Error_는_하이픈이다(CapturedOutput output) throws Exception {
        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new SocialLoginException(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE));

        assertThat(output.getAll())
                .contains("oauth2Error=- ")
                .contains("exception=SocialLoginException");
    }

    // 경계: OAuth2 오류 코드는 영문자·숫자·_·.·- 로 된 64자 이하만 그대로, 아니면 invalid
    @Test
    void OAuth2_오류_코드가_허용_문자로_된_64자면_로그에_그대로_남는다(CapturedOutput output) throws Exception {
        String code64 = "provider.error-code_" + "9".repeat(44);
        assertThat(code64).hasSize(64);

        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error(code64)));

        assertThat(output.getAll()).contains(code64);
    }

    @Test
    void OAuth2_오류_코드가_65자면_로그에_그대로_남지_않고_invalid_로_남는다(CapturedOutput output) throws Exception {
        String code65 = "z".repeat(65);

        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error(code65)));

        assertThat(output.getAll())
                .doesNotContain(code65)
                .contains("oauth2Error=invalid ")
                .contains("OAuth2AuthenticationException");
    }

    @Test
    void OAuth2_오류_코드에_줄바꿈이_있으면_로그에_그대로_남지_않고_invalid_로_남는다(CapturedOutput output)
            throws Exception {
        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error("access_denied\nFORGED-LOG-LINE")));

        assertThat(output.getAll())
                .doesNotContain("FORGED-LOG-LINE")
                .contains("oauth2Error=invalid ")
                .contains("OAuth2AuthenticationException");
    }

    @Test
    void OAuth2_오류_코드에_허용되지_않은_문자가_있으면_로그에_invalid_로_남는다(CapturedOutput output) throws Exception {
        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(new OAuth2Error("bad code=private@example.com")));

        assertThat(output.getAll())
                .doesNotContain("private@example.com")
                .contains("oauth2Error=invalid ");
    }

    @Test
    void 실패_로그에는_예외_메시지_오류_설명_오류_URI_값이_없다(CapturedOutput output) throws Exception {
        OAuth2Error error = new OAuth2Error("invalid_token_response",
                "description nick=설명닉네임 email=desc@example.com token=desc-token-value",
                "https://errors.example.com/uri-value-must-not-be-logged");

        handler.onAuthenticationFailure(kakaoCallback(), new MockHttpServletResponse(),
                new OAuth2AuthenticationException(error, "message-value-must-not-be-logged"));

        assertThat(output.getAll())
                .contains("invalid_token_response")
                .doesNotContain("설명닉네임")
                .doesNotContain("desc@example.com")
                .doesNotContain("desc-token-value")
                .doesNotContain("uri-value-must-not-be-logged")
                .doesNotContain("message-value-must-not-be-logged")
                .doesNotContain(CODE_VALUE)
                .doesNotContain(STATE_VALUE);
    }
}
