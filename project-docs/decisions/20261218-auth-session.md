---
title: 로그인 상태는 서버 세션 쿠키, 로그아웃은 우리 세션만 종료, 세션 만료 30분
date: 2026-12-18
area: auth
ids: [AU1, AU1.3]
status: 확정
replaces: []
resolves: []
---

## 결정

- 로그인 상태는 서버 세션으로 유지한다. 세션 쿠키는 HttpOnly·Secure·SameSite=Lax 로 준다. JWT 는 쓰지 않는다. 공급자 토큰을 브라우저에 주지 않는다.
- 세션 만료는 기본값 30분(마지막 요청 기준)이다.
- 로그아웃(AU1.3)은 우리 서비스 세션만 끝낸다. 공급자 로그아웃·연결 끊기(unlink)는 하지 않는다.
- CSRF 는 Spring Security 기본 방어를 유지하고, 토큰은 쿠키로 준다(쿠키 `XSRF-TOKEN` → 요청 헤더 `X-XSRF-TOKEN`). 로그아웃은 CSRF 토큰이 있는 POST 다.

## 이유

오너 답변(2026-12-18, 착수 질문 Q3). 같은 출처 SPA(`/api` 프록시)라 쿠키 세션이 가장 단순하고, 로그아웃·강제 만료가 쉽다.

## 영향

backend 보안 설정·application.yml(세션 쿠키·만료), frontend 로그아웃 요청(CSRF 헤더).

## 관련

20261218-auth-oauth-flow
