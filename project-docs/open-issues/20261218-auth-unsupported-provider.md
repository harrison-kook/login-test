---
title: 1차에 쓰지 않는 공급자(naver)·모르는 공급자 경로로 오면
date: 2026-12-18
area: auth
ids: [AU1, AU1.1]
status: 미결
---

## 확인할 것

1. 1차에 `GET /api/auth/oauth2/authorization/naver`로 오면 어떤 응답인가(`/login?error=PROVIDER_DISABLED`, `UNKNOWN`, 404).
2. 모르는 공급자(`/api/auth/oauth2/authorization/foo`)로 오면 어떤 응답인가.
3. 콜백에 `error=access_denied`는 있는데 `state`가 없으면 ACCESS_DENIED 인가 INVALID_STATE 인가.

## 지금 상태

테스트하지 않았다(가정해 정하지 않음). `state`가 없고 `code`만 있는 콜백은 결정대로 INVALID_STATE 로 테스트했다.

## 선택지

없음(결정 필요)

## 영향 받는 곳

AU1 보안 설정(oauth2Login), SocialLoginFailureHandler
