---
title: Swagger UI·/v3/api-docs 는 local·local-fake 프로필에서만 켠다
date: 2026-12-18
area: auth
ids: [AU1]
status: 확정
replaces: []
resolves: []
---

## 결정

- springdoc 의 Swagger UI(`/swagger-ui/**`, `/swagger-ui.html`)와 API 문서(`/v3/api-docs/**`)는 기본(운영) 프로필에서 끈다. 기본 프로필에서는 이 경로가 없다(인증 여부와 상관없이 문서를 내주지 않는다).
- Spring 프로필 `local` 또는 `local-fake`가 켜져 있을 때만 켜고, 그때는 로그인 없이 볼 수 있다.
- `local` 프로필은 이 결정으로 새로 둔다(로컬 개발용, 실제 공급자 키 사용). `local-fake`는 결정 20261218-auth-oauth-flow 의 가짜 공급자 프로필이다.

## 이유

PM 테스트 리뷰 답변(2026-12-18). 운영에서 API 구조를 공개하지 않고, 로컬 개발에서는 CLAUDE.md 가 정한 API 문서 도구(springdoc)를 쓴다.

## 영향

backend 설정(application.yml, 프로필별 설정), 보안 설정(문서 경로 허용), project-docs/guide/env.md(`SPRING_PROFILES_ACTIVE`).

## 관련

20261218-auth-oauth-flow, 20261218-auth-dependencies-security-oauth2-starter
