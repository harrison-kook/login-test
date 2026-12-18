---
title: 1차에 쓰지 않는 공급자(naver)·모르는 공급자 경로로 오면
date: 2026-12-18
area: auth
ids: [AU1, AU1.1]
status: 해소
---

## 확인할 것

1. 1차에 `GET /api/auth/oauth2/authorization/naver`로 오면 어떤 응답인가(`/login?error=PROVIDER_DISABLED`, `UNKNOWN`, 404).
2. 모르는 공급자(`/api/auth/oauth2/authorization/foo`)로 오면 어떤 응답인가.
3. 콜백에 `error=access_denied`는 있는데 `state`가 없으면 ACCESS_DENIED 인가 INVALID_STATE 인가.

## 지금 상태

테스트하지 않았다(가정해 정하지 않음). `state`가 없고 `code`만 있는 콜백은 결정대로 INVALID_STATE 로 테스트했다.

## 선택지

없음(결정 필요)

## 추천(PM 확인 전, 2026-12-18 지휘 세션 작성)

1. 1차의 naver 는 키가 없는 공급자와 같게 `/login?error=PROVIDER_DISABLED`.
2. 모르는 공급자는 `/login?error=UNKNOWN`(사용자가 주소를 잘못 친 경우에도 로그인 화면으로 돌아오게).
3. state 가 없으면 `error=access_denied`가 있어도 INVALID_STATE(우리가 보낸 인가 요청인지 확인할 수 없는 콜백은 믿지 않는다. Spring Security 기본 동작과 같다).

## 영향 받는 곳

AU1 보안 설정(oauth2Login), SocialLoginFailureHandler

## 해소

결정 20261218-auth-login-hardening (4번). 추천안(`/login?error`)과 달리 PM 이 404 로 정했다.
