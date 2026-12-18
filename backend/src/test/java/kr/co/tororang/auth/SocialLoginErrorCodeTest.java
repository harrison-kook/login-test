package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

/**
 * 인증 실패 → 오류 코드(결정 20261218-auth-screens-errors).
 * Spring Security OAuth2 클라이언트가 실패를 알리는 표준 오류 코드를 결정의 오류 코드 뜻에 맞춰 본다.
 */
class SocialLoginErrorCodeTest {

    @ParameterizedTest
    @EnumSource(SocialLoginErrorCode.class)
    void 우리가_판단한_실패는_그_오류_코드(SocialLoginErrorCode code) {
        assertThat(SocialLoginErrorCode.from(new SocialLoginException(code))).isEqualTo(code);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            // 사용자가 공급자 동의 화면에서 취소
            "access_denied, ACCESS_DENIED",
            // 인가 요청을 찾을 수 없음(재사용·만료된 콜백, 다른 세션)
            "authorization_request_not_found, INVALID_STATE",
            // state 불일치
            "invalid_state_parameter, INVALID_STATE",
            // 공급자 토큰 응답 오류·시간 초과
            "invalid_token_response, PROVIDER_ERROR",
            // 공급자 사용자 정보 응답 오류·시간 초과
            "invalid_user_info_response, PROVIDER_ERROR",
            // 그 밖
            "some_unexpected_error, UNKNOWN",
    })
    void OAuth2_표준_오류는_결정의_오류_코드로(String oauth2ErrorCode, SocialLoginErrorCode expected) {
        OAuth2AuthenticationException exception = new OAuth2AuthenticationException(new OAuth2Error(oauth2ErrorCode));

        assertThat(SocialLoginErrorCode.from(exception)).isEqualTo(expected);
    }

    @Test
    void OAuth2_가_아닌_인증_실패는_UNKNOWN() {
        assertThat(SocialLoginErrorCode.from(new BadCredentialsException("bad"))).isEqualTo(SocialLoginErrorCode.UNKNOWN);
    }
}
