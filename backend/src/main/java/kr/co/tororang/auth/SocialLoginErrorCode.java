package kr.co.tororang.auth;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

/**
 * 로그인 실패 오류 코드. 실패하면 /login?error=&lt;코드&gt; 로 돌려보낸다(결정 20261218-auth-screens-errors).
 */
public enum SocialLoginErrorCode {
    /** 사용자가 공급자 동의 화면에서 취소 */
    ACCESS_DENIED,
    /** state 불일치·누락, 인가 요청을 찾을 수 없음(재사용·만료된 콜백 포함) */
    INVALID_STATE,
    /** 공급자 토큰·사용자 정보 응답 오류, 시간 초과 */
    PROVIDER_ERROR,
    /** 필수 항목(닉네임)을 받지 못함 */
    MISSING_REQUIRED_ATTRIBUTE,
    /** 공급자 키가 설정되지 않아 로그인이 꺼져 있음 */
    PROVIDER_DISABLED,
    /** 그 밖의 실패 */
    UNKNOWN;

    /**
     * 인증 실패 예외를 오류 코드로 바꾼다.
     * Spring Security OAuth2 클라이언트의 오류 코드: access_denied(공급자 취소),
     * authorization_request_not_found·invalid_state_parameter·invalid_request(콜백에 state 가 없어 인가 응답이 아님) → INVALID_STATE,
     * invalid_token_response·invalid_user_info_response → PROVIDER_ERROR.
     * 공급자 토큰·사용자 정보 경계는 공급자 오류를 이 두 코드로 바꿔 던진다(SocialAccessTokenResponseClient, SocialUserInfoClient).
     */
    public static SocialLoginErrorCode from(AuthenticationException exception) {
        if (exception instanceof SocialLoginException social) {
            return social.errorCode();
        }
        if (!(exception instanceof OAuth2AuthenticationException oauth2) || oauth2.getError() == null) {
            return UNKNOWN;
        }
        return switch (String.valueOf(oauth2.getError().getErrorCode())) {
            case "access_denied" -> ACCESS_DENIED;
            case "authorization_request_not_found", "invalid_state_parameter", "invalid_request" -> INVALID_STATE;
            case "invalid_token_response", "invalid_user_info_response" -> PROVIDER_ERROR;
            default -> UNKNOWN;
        };
    }
}
