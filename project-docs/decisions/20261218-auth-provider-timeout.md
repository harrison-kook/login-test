---
title: 공급자 호출 시간 제한은 설정 app.oauth.http.* (연결 5초, 응답 10초 기본)
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 확정
replaces: []
resolves: [20261218-auth-provider-timeout]
---

## 결정

- 백엔드가 공급자(카카오, 2차 네이버)의 토큰 엔드포인트와 사용자 정보 엔드포인트를 부를 때 시간 제한을 둔다.
  - `app.oauth.http.connect-timeout`: 연결 시간 제한, 기본 5초
  - `app.oauth.http.read-timeout`: 응답 대기 시간 제한, 기본 10초
- 두 값은 토큰 호출과 사용자 정보 호출 모두에 적용한다. 설정으로 바꿀 수 있다(환경변수 `APP_OAUTH_HTTP_CONNECT_TIMEOUT`, `APP_OAUTH_HTTP_READ_TIMEOUT`, Spring Boot 기간 형식 예: `5s`).
- 시간을 넘기면 다른 공급자 오류와 같이 `PROVIDER_ERROR`로 로그인 화면에 돌려보낸다(결정 20261218-auth-screens-errors).
- local-fake 는 네트워크를 쓰지 않으므로 적용 대상이 아니다.

## 이유

PM 답변(2026-12-18, 미결 초안 선택지 B). 시간 제한이 없으면 카카오 장애 때 요청 스레드가 묶인다.

## 영향

backend `SocialAccessTokenResponseClient`, `SocialUserInfoClient`, 설정 클래스, `project-docs/guide/env.md`.

## 관련

20261218-auth-screens-errors, 20261218-auth-oauth-flow
