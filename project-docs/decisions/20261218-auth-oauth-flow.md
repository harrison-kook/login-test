---
title: OAuth 흐름은 백엔드 주도, 로컬 콜백은 Vite 프록시(5173), 시험은 공급자 경계 테스트 더블·local-fake 프로필
date: 2026-12-18
area: auth
ids: [AU1, AU1.1, AU1.2]
status: 확정
replaces: []
resolves: []
---

## 결정

- 인가 요청·state 검증·code 교환·사용자 정보 조회·세션 생성은 백엔드가 한다. 프런트는 로그인 시작 주소로 이동만 하고, 결과는 백엔드가 프런트 경로로 돌려보낸다(성공 `/`, 실패 `/login?error=<오류 코드>`).
- 경로는 Vite 프록시를 거치도록 모두 `/api` 아래에 둔다.
  - 로그인 시작: `GET /api/auth/oauth2/authorization/{provider}` (provider: `kakao`, 2차 `naver`)
  - 공급자 콜백: `GET /api/auth/oauth2/callback/{provider}`
  - 내 정보: `GET /api/me` (미로그인 401)
  - 로그아웃: `POST /api/auth/logout` (CSRF 토큰 필요)
- 로컬 콜백 URL 은 Vite 개발 서버를 거치는 `http://localhost:5173/api/auth/oauth2/callback/{provider}` 이다. 운영 주소는 정해지면 환경변수로 준다.
- 공급자 앱 키·시크릿은 환경변수(예: `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET`, 2차 `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET`)로만 받는다. 저장소·문서·로그에 값을 넣지 않는다. 키 발급과 공급자 콘솔의 콜백 등록은 나중에 오너 계정으로 한다.
- 테스트는 공급자 경계 인터페이스(사용자 정보 조회)와 테스트 더블로 한다. 실제 공급자·네트워크에 붙지 않는다. WireMock·MockWebServer 는 테스트 더블로 부족할 때만, 보고한 뒤 쓴다.
- 로컬 개발용 가짜 공급자는 Spring 프로필 `local-fake`에서만 켠다. 다른 프로필(운영 포함)에서는 그 경로가 없다.

## 이유

오너 답변(2026-12-18, 착수 질문 Q4·Q5). client secret 과 state 검증을 서버에만 두고 토큰을 브라우저에 남기지 않는다. 경로를 `/api` 아래에 둔 것은 Vite 프록시(`/api`만 넘김)로 로컬 5173 콜백을 쓰라는 답에 맞추기 위해서다.

## 영향

backend 보안 설정(oauth2Login 경로), frontend 로그인 버튼 링크·로그아웃, local-fake 프로필.

## 관련

20261218-auth-session, 20261218-auth-dependencies
