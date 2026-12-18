---
title: 백엔드 테스트 DB 스키마는 project-docs/db DDL 을 Testcontainers PostgreSQL 에 그대로 넣는다
date: 2026-12-18
area: auth
ids: [AU1]
status: 확정
replaces: []
resolves: []
---

## 결정

- 백엔드 통합 테스트는 Testcontainers PostgreSQL 컨테이너를 띄우고, `project-docs/db/`의 DDL 스크립트를 그대로 실행해 스키마를 만든다. 앱(JPA)이 스키마를 만들거나 바꾸지 않는다.
- 새 DDL 스크립트를 더하면 테스트 스키마 준비도 그 파일을 실행 순서대로 읽게 한다.
- 테스트 데이터는 클래스마다 고정 범위의 공급자 사용자 ID 를 쓴다(테스트끼리 겹치지 않게).

## 이유

PM 테스트 리뷰 답변(2026-12-18)으로 승인. 사람이 운영에 실행할 스크립트와 테스트 스키마를 같은 파일로 맞춰, 스크립트 오류를 테스트에서 먼저 잡는다(결정 20261218-auth-db).

## 영향

backend/src/test 의 DB 지원 코드(`support/PostgresTestDatabase`), `project-docs/db/`.

## 관련

20261218-auth-db
