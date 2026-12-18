package kr.co.tororang.auth;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

/** 우리 쪽에서 판단한 로그인 실패(예: 필수 항목 없음). */
public class SocialLoginException extends OAuth2AuthenticationException {

    private final SocialLoginErrorCode errorCode;

    public SocialLoginException(SocialLoginErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
    }

    /** 원인 예외를 담는다(메시지·로그에 원인 내용을 넣지 않는다). */
    public SocialLoginException(SocialLoginErrorCode errorCode, Throwable cause) {
        super(new OAuth2Error(errorCode.name()), cause);
        this.errorCode = errorCode;
    }

    public SocialLoginErrorCode errorCode() {
        return errorCode;
    }
}
