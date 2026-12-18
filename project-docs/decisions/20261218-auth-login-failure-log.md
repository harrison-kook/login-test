---
title: 로그인 실패 로그에 OAuth2 오류 코드와 예외 클래스 이름을 함께 남긴다
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 확정
replaces: []
resolves: []
---

## 결정

- 로그인 실패 로그(`SocialLoginFailureHandler`)에 지금의 provider 와 오류 코드(`SocialLoginErrorCode`)에 더해 다음 두 가지를 남긴다.
  - Spring OAuth2 오류 코드(`OAuth2Error.errorCode`, 예 `invalid_token_response`). OAuth2 예외가 아니거나 오류가 없으면 `-`. 우리 쪽에서 판단한 실패(`SocialLoginException`)는 Spring OAuth2 예외를 상속하지만 OAuth2 오류 코드가 아니므로 `-`로 적는다(`error`에 이미 같은 코드가 있다).
  - 예외 클래스의 단순 이름(예 `OAuth2AuthenticationException`, `SocialLoginException`).
- OAuth2 오류 코드는 영문자·숫자·`_`·`.`·`-`로만 된 64자 이하일 때만 그대로 남기고, 아니면 `invalid`로 남긴다. 공급자가 콜백 `error` 파라미터로 보낸 값이 오류 코드가 될 수 있어서, 줄바꿈이나 긴 값이 로그에 들어가지 않게 한다.
- 예외 메시지·오류 설명(`description`)·오류 URI, 닉네임·이메일·공급자 사용자 ID·토큰·code·state 값은 여전히 남기지 않는다.
- 로그 형식: `간편로그인 실패 provider=<공급자|unknown> error=<SocialLoginErrorCode> oauth2Error=<OAuth2 오류 코드|invalid|-> exception=<예외 클래스 단순 이름>`. 예: OAuth2 예외가 아닌 실패(`SocialLoginException`)는 `oauth2Error=-`.

이 결정은 결정 20261218-auth-screens-errors 의 "로그에는 provider 와 오류 코드만"을 넓힌다. 나머지는 그대로다.

## 이유

실제 카카오 로그인 확인(2026-12-18) 때 실패 로그가 provider 와 `SocialLoginErrorCode`만 남겨, 토큰 교환·사용자 정보 단계에서 실패하면 원인(예 `invalid_token_response`·`invalid_user_info_response`, 예외 종류)을 서버 로그로 가려낼 수 없었다. 오너가 실패 로그 개선을 함께 하기로 정했다(2026-12-18, PM 전달). 오류 코드 형식 제한은 로그에 바깥 값이 그대로 들어가지 않게 하려는 보안 규칙(개인정보·비밀값을 남기지 않는다)을 따른 것이고, PM 이 승인했다(2026-12-18). 로그 형식(`oauth2Error=-` 표기 포함)도 PM 이 정했다(2026-12-18, review-mr 답변).

## 영향

backend `SocialLoginFailureHandler`와 그 테스트.

## 관련

20261218-auth-screens-errors, 20261218-auth-kakao-scope-nickname-only
