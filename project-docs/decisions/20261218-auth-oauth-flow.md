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
- 공급자 콜백 URI(로컬 기본값)는 Vite 개발 서버(5173)를 거친다: 카카오 `http://localhost:5173/api/auth/oauth2/callback/kakao`, 네이버(2차) `http://localhost:5173/api/auth/oauth2/callback/naver`. Vite 가 `/api`를 백엔드(8080)로 넘긴다. 콜백 URI 는 환경변수 `KAKAO_REDIRECT_URI`·`NAVER_REDIRECT_URI`로 바꿀 수 있다(운영 주소는 정해지면 이것으로 준다). 바꿀 때도 경로는 `/api/auth/oauth2/callback/{provider}`여야 한다(백엔드가 이 경로로 콜백을 받는다).
- 키 설정은 오너의 기존 프로젝트 simplelogin 과 같은 환경변수 이름을 쓴다(같은 키를 두 프로젝트에서 쓰기 위해): `KAKAO_CLIENT_ID`, `KAKAO_CLIENT_SECRET`(선택), `KAKAO_REDIRECT_URI`, `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET`, `NAVER_REDIRECT_URI`. `application.yml`에는 `${KAKAO_CLIENT_ID:}`처럼 자리만 두고 값을 넣지 않는다. 키는 오너가 자기 PC 사용자 환경변수로 직접 넣는다. 저장소·문서·로그에 값을 넣지 않는다. 키 발급과 공급자 콘솔의 콜백 등록은 오너 계정으로 한다. 변수 표는 `project-docs/guide/env.md`.
- 공급자 키가 비어 있으면(`KAKAO_CLIENT_ID`가 없거나 공백) **그 공급자의 로그인만 꺼진다**. 앱은 정상으로 뜨고, 시작 때 경고 로그에 꺼진 공급자와 비어 있는 환경변수 이름을 남긴다(값은 남기지 않는다). 꺼진 공급자의 로그인 시작 주소나 콜백 주소로 오면 로그인 화면으로 돌려보내고 오류 코드 `PROVIDER_DISABLED`를 준다(콜백은 PM 답변 2026-12-18 로 더함). `KAKAO_CLIENT_SECRET`은 선택이라 비어 있어도 카카오 로그인은 켜진다.
- 1차에는 카카오만 로그인에 쓴다. `NAVER_*` 변수는 이름만 맞춰 두고 2차(AU1.1)에서 쓴다.
- 테스트는 공급자 경계 인터페이스(사용자 정보 조회)와 테스트 더블로 한다. 실제 공급자·네트워크에 붙지 않는다. WireMock·MockWebServer 는 테스트 더블로 부족할 때만, 보고한 뒤 쓴다.
- 로컬 개발용 가짜 공급자는 Spring 프로필 `local-fake`에서만 켠다. 이 프로필에서는 공급자 키 환경변수가 없어도 카카오 로그인이 가짜 공급자로 동작한다. 다른 프로필(운영 포함)에서는 가짜 공급자 경로가 없다.

## 이유

오너 답변(2026-12-18, 착수 질문 Q4·Q5). client secret 과 state 검증을 서버에만 두고 토큰을 브라우저에 남기지 않는다. 환경변수 이름·키가 비었을 때 동작·콜백 URI 는 오너 추가 지시(2026-12-18, PM 전달, simplelogin 방식)로 정했다. 키가 비면 앱 기동 실패가 아니라 그 공급자만 끄는 쪽을 고른 이유: 키가 없는 팀원·CI·`local-fake`에서도 앱과 다른 공급자가 동작해야 한다. simplelogin 은 `http://localhost:8080/login/oauth2/callback/{provider}`를 쓰지만, 이 저장소는 로컬 콜백을 Vite 프록시(5173)로 받기로 해 경로가 다르다. 경로를 `/api` 아래에 둔 것은 Vite 프록시(`/api`만 넘김)로 로컬 5173 콜백을 쓰라는 답에 맞추기 위해서다.

## 영향

backend 보안 설정(oauth2Login 경로)·`application.yml`(환경변수 자리), README·`project-docs/guide/env.md`(환경변수 표), frontend 로그인 버튼 링크·로그아웃, local-fake 프로필.

## 관련

20261218-auth-session, 20261218-auth-dependencies
