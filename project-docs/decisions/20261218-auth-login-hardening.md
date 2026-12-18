---
title: 로그인 보안 세부 — 성공 이동 "/" 고정, 세션 고정 방지, 미설정 공급자 404, 카카오 인증 방식·scope, CSRF SPA 방식, 동시 첫 로그인
date: 2026-12-18
area: auth
ids: [AU1, AU1.2, AU1.3]
status: 확정
replaces: []
resolves: [20261218-auth-unsupported-provider, 20261218-auth-csrf-cookie-issue]
---

## 결정

1. **성공 뒤 이동은 늘 `/`** 다. 로그인 전에 막혔던 요청 주소(SavedRequest)나 로그인 시작 주소의 쿼리(`redirect`·`continue` 등)로 보내지 않는다(열린 리다이렉트 방지).
2. **세션 고정 방지**: 첫 로그인·재로그인 모두 로그인 성공 때 세션 ID 를 바꾼다. 옛 세션 ID 로는 로그인 상태가 아니다(`/api/me` 401).
3. **리다이렉트 Location** 은 상대 경로이거나 요청 Host 와 같은 호스트다(다른 호스트로 보내지 않는다).
4. **설정되지 않은 공급자**(1차의 `naver` 포함, 모르는 이름)의 `/api/auth/oauth2/authorization/{x}`·`/api/auth/oauth2/callback/{x}` 는 404 다. 스택·예외 메시지를 노출하지 않고, `/login?error`로 보내지 않는다. 카카오처럼 설정된 공급자의 키가 비어 꺼진 경우는 결정 20261218-auth-oauth-flow 대로 `/login?error=PROVIDER_DISABLED`다. 카카오 콜백에 `error=access_denied`가 있어도 `state`가 없으면 INVALID_STATE 다.
5. **카카오 토큰 요청 클라이언트 인증 방식**: `KAKAO_CLIENT_SECRET`이 있으면 `client_secret_post`, 없으면(빈 값·공백) `none`(client_id 를 요청 본문으로 보낸다). Spring 기본값 `client_secret_basic`은 쓰지 않는다. **scope** 는 `profile_nickname`(필수 동의), `account_email`(선택 동의) 두 개다. 근거: 카카오 로그인 공개 문서(REST API, 토큰 받기·동의 항목), 오너 결정(닉네임 필수·이메일 선택). **바뀜**: scope 는 `profile_nickname` 하나로 바꿨다(결정 20261218-auth-kakao-scope-nickname-only, 2026-12-18).
6. **local-fake 가짜 인가 화면**은 설정된 카카오 콜백 URI 와 다른 `redirect_uri`가 오면 400 이고 Location 을 주지 않는다(실제 카카오와 같게). 기본 프로필에서는 로그인한 세션이어도 `/api/fake-oauth/**`가 404 다.
7. **CSRF 는 SPA 방식**: `CookieCsrfTokenRepository.withHttpOnlyFalse()`와 SPA 용 CSRF 처리기를 쓴다. `XSRF-TOKEN` 쿠키는 HttpOnly 가 아니어서 프런트가 읽을 수 있고, 모든 응답에서 쿠키를 준다. 프런트는 쿠키 원값을 `X-XSRF-TOKEN` 헤더로 보낸다(원값 방식은 SPA 처리기를 전제한다. 기본 XOR 처리기면 실패한다). 쿠키가 없을 때 프런트 로그아웃 동작은 미결 20261218-auth-logout-response 에서 정한다.
8. **동시 첫 로그인**: 같은 공급자 계정으로 동시에 처음 로그인해 유일 제약에 진 요청은 이미 만들어진 회원을 다시 조회해 그 회원으로 로그인시킨다(실패로 두지 않는다).
9. **기록**: 세션에 두는 `SocialLoginPrincipal`은 지금 `Serializable`이 아니다. 세션을 서버 메모리에 두는 동안은 문제가 없지만, 세션 저장소를 JDBC·Redis 등으로 바꾸면 직렬화가 필요하다(그때 함께 바꾼다).

## 이유

QA 테스트 리뷰(46b483e 기준, Should 1~5·Nit 1~5)와 PM 확정(2026-12-18). 4는 PM 이 초안 추천(`/login?error`) 대신 404 로 정했다.

## 영향

backend 보안 설정(oauth2Login 성공·실패 처리, 세션, CSRF), `SocialClientRegistrations`, `FakeOAuthProviderController`, `MemberService`, frontend `api/auth.js`(CSRF 헤더).

## 관련

20261218-auth-oauth-flow, 20261218-auth-session, 20261218-auth-scope-member, 미결 20261218-auth-logout-response, 20261218-auth-local-fake-flow, 20261218-auth-relogin-profile-update

## 후속(이번 MR 밖)

- 5번(카카오 토큰 요청 인증 방식)을 실제 토큰 호출 빈이 카카오 형식(client_id 본문 전송, client_secret_post·none)으로 요청하는지 로컬 소켓으로 받아 확인하는 테스트는 다음 작업에서 더한다(QA 재확인 Nit 1, 2026-12-18). 지금은 ClientRegistration 설정값만 테스트로 고정되어 있다.

- 사용자 정보 호출은 시간 제한을 넣으려고 `DefaultOAuth2UserService.setRestOperations`(RestTemplate, Spring 7 에서 제거 예정 API)를 쓴다. Spring Security 가 RestClient 판 사용자 정보 서비스를 주면 그것으로 바꾼다(QA 구현 리뷰 Nit 4, 2026-12-18).
