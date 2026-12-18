---
title: 로그인·홈 화면 접근성 3가지, 동시 가입 재조회 실패는 UNKNOWN, 로그아웃 때 JSESSIONID 삭제, local-fake 시작 경고
date: 2026-12-18
area: auth
ids: [AU1, AU1.2, AU1.3]
status: 확정
replaces: []
resolves: []
---

## 결정

접근성(로그인 화면 `/login`, 홈 `/`)
1. **본문 바로가기**: 화면 맨 앞(첫 포커스 요소)에 "본문 바로가기" 링크를 둔다. 누르면 본문(`main`)으로 포커스가 간다. 이 앱은 경로(pathname) 라우팅이라 해시 앵커가 화면을 바꾸지 않는다.
2. **화면 제목**: 화면마다 `h1`을 하나 둔다. 제목 글은 구현에서 정하고 리뷰 때 확인한다(문구는 미결 20261218-auth-error-messages 와 함께 확정).
3. **오류 문구 알림**: 로그인 화면의 오류 코드 문구와 홈의 로그아웃 실패 문구는 `role="alert"`로 보여 스크린리더가 읽게 한다.

QA 구현 리뷰 Nit(2026-12-18)
4. 동시 첫 로그인에서 유일 제약에 진 뒤 다시 조회해도 공급자 계정이 없으면 `SocialLoginException(UNKNOWN)`(원인 예외는 cause)으로 끝내고 `/login?error=UNKNOWN`으로 보낸다(500 을 내지 않는다).
5. 로그아웃할 때 세션 쿠키 `JSESSIONID`도 지운다.
6. `local-fake` 프로필이 켜져 있으면 앱 시작 때 WARN 로그를 한 줄 남긴다: 가짜 공급자 사용 중, 운영 금지. 운영 프로필에 `local-fake`를 넣지 않는다(project-docs/guide/env.md).

## 이유

PM 정정 지시와 QA 구현 리뷰(e2947a6..644ef34, Must 0 / Should 0 / Nit 4) 반영(2026-12-18). 홈의 로딩·오류 상태는 후속이다(미결 20261218-auth-screen-states).

## 영향

frontend `LoginPage`·`HomePage`(바로가기·h1·role=alert), backend `MemberService`, 보안 설정(로그아웃), local-fake 시작 로그, env.md.

## 관련

20261218-auth-screens-errors, 20261218-auth-login-hardening, 20261218-auth-logout-relogin-fake, 미결 20261218-auth-screen-states
