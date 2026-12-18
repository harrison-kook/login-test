---
title: 로그인 오류 코드별 화면 문구
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 미결
---

## 확인할 것

1. 오류 코드(ACCESS_DENIED, INVALID_STATE, PROVIDER_ERROR, MISSING_REQUIRED_ATTRIBUTE, PROVIDER_DISABLED, UNKNOWN)마다 로그인 화면에 보여 줄 문구.

## 지금 상태

오류 코드와 "로그인 화면에 코드별 문구"는 결정 20261218-auth-screens-errors 로 정해졌지만, 문구는 정해지지 않았다. 프런트는 문구를 한 곳(`frontend/web/src/auth/errorMessages.js`)의 상수로 두고, 테스트는 그 상수를 기준으로 본다. 지금 상수의 글은 초안이며, 확정되면 그 파일만 바꾼다.

초안
- ACCESS_DENIED: 카카오 로그인을 취소했습니다.
- INVALID_STATE: 로그인 요청이 만료되었거나 올바르지 않습니다. 다시 시도해 주세요.
- PROVIDER_ERROR: 카카오에서 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.
- MISSING_REQUIRED_ATTRIBUTE: 닉네임 제공에 동의해야 로그인할 수 있습니다.
- PROVIDER_DISABLED: 지금은 카카오 로그인을 사용할 수 없습니다.
- UNKNOWN: 로그인하지 못했습니다. 다시 시도해 주세요.
- (홈) 로그아웃 실패: 로그아웃하지 못했습니다. 다시 시도해 주세요. — 결정 20261218-auth-logout-relogin-fake 2번, 상수 `LOGOUT_FAILED_MESSAGE`

## 선택지

없음(문구 확정 필요)

## 영향 받는 곳

frontend 로그인 화면
