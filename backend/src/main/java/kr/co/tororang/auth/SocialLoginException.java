package kr.co.tororang.auth;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

/** 우리 쪽에서 판단한 로그인 실패(예: 필수 항목 없음). */
public class SocialLoginException extends OAuth2AuthenticationException {

    private final SocialLoginErrorCode errorCode;

    public SocialLoginException(SocialLoginErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
    }

    public SocialLoginErrorCode errorCode() {
        return errorCode;
    }
}
