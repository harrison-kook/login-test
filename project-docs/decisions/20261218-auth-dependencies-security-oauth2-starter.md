---
title: OAuth2 클라이언트 starter 를 spring-boot-starter-security-oauth2-client 로 바꾼다(간편로그인 의존성 목록 갱신)
date: 2026-12-18
area: auth
ids: [AU1]
status: 확정
replaces: [20261218-auth-dependencies]
resolves: []
---

## 결정

승인된 의존성은 아래뿐이다. 이 밖의 의존성은 승인 전에 추가하지 않는다. 버전을 적지 않은 것은 Spring Boot 4.2.0 BOM 이 관리한다.

- `spring-boot-starter-security`
- `spring-boot-starter-security-oauth2-client` — 옛 이름 `spring-boot-starter-oauth2-client`는 Boot 4.2 에서 deprecated 라 바꾼다.
- `spring-boot-starter-data-jpa`
- `org.postgresql:postgresql` (runtime)
- `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.0` — BOM 밖이라 고정(Spring Boot 4.2.0 으로 빌드된 판)
- `spring-security-test` (test)
- `org.testcontainers:testcontainers-postgresql` (test)
- 슬라이스 테스트 모듈(`spring-boot-starter-data-jpa-test` 등)은 추가하지 않는다.
- WireMock·MockWebServer 는 쓰지 않는다.
- 프런트(`frontend/web`)는 추가하지 않는다.

## 이유

PM 테스트 리뷰 답변(2026-12-18). 이름 변경만 있고 기능은 같다.

## 영향

backend/build.gradle.

## 관련

20261218-auth-oauth-flow
