---
title: 간편로그인에 승인된 백엔드 의존성 목록(프런트 추가 없음)
date: 2026-12-18
area: auth
ids: [AU1]
status: 폐기됨
replaces: []
resolves: []
---

## 결정

승인된 의존성은 아래뿐이다. 이 밖의 의존성은 승인 전에 추가하지 않는다. 버전을 적지 않은 것은 Spring Boot 4.2.0 BOM 이 관리한다.

- `spring-boot-starter-security`
- `spring-boot-starter-oauth2-client`
- `spring-boot-starter-data-jpa`
- `org.postgresql:postgresql` (runtime)
- `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.3.0` — BOM 밖이라 고정. 3.3.0 은 Spring Boot 4.2.0 으로 빌드된 판이다(Maven Central `springdoc-openapi-3.3.0.pom` 확인, 2026-12-18).
- `spring-security-test` (test)
- `org.testcontainers:testcontainers-postgresql` (test)
- WireMock·MockWebServer 는 테스트 더블로 부족할 때만, 넣기 전에 보고한다.
- 프런트(`frontend/web`)는 추가하지 않는다.

## 이유

오너 답변(2026-12-18, 착수 질문 Q9). 인가 요청·state·code 교환·세션 로그인·CSRF·로그아웃을 표준 구현으로 처리해 보안 실수를 줄인다.

## 영향

backend/build.gradle.

## 관련

20261218-auth-oauth-flow, 20261218-auth-db
