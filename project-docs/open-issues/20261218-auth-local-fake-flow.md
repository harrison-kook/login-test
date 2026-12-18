---
title: local-fake 가짜 공급자의 code 교환·사용자 정보와 성공 흐름
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 해소
---

## 확인할 것

1. local-fake 에서 code 교환(토큰)과 사용자 정보 조회는 어디서 무엇을 돌려주는가(가짜 사용자의 공급자 사용자 ID·닉네임·이메일).
2. 가짜 인가 화면이 받는 `redirect_uri`를 검사하는가(콜백 경로만 허용 등).
3. local-fake 인데 `KAKAO_CLIENT_ID`도 있으면 실제 카카오인가 가짜인가.

## 지금 상태

스텁에는 가짜 인가 화면(`/api/fake-oauth/authorize`)만 있다. 테스트는 local-fake 에서 로그인 시작이 가짜 인가 화면으로 가고, 가짜 인가 화면이 code 와 같은 state 를 붙여 돌려보내는 것만 본다. 위 항목은 테스트하지 않았다(가정해 정하지 않음).

## 선택지

없음(결정 필요)

## 추천(PM 확인 전, 2026-12-18 지휘 세션 작성)

1. code 교환과 사용자 정보 조회는 앱 안의 가짜 구현(공급자 경계 자리)이 네트워크 없이 처리한다. 가짜 사용자는 하나로 고정한다: 공급자 사용자 ID `local-fake-1`, 닉네임 `로컬 사용자`, 이메일 없음.
2. 가짜 인가 화면은 `redirect_uri`가 이 앱의 카카오 콜백 경로(`/api/auth/oauth2/callback/kakao`)로 끝날 때만 돌려보내고, 아니면 400(열린 리다이렉트 방지).
3. local-fake 이면 `KAKAO_CLIENT_ID`가 있어도 항상 가짜 공급자를 쓴다(로컬 시험 중 실제 카카오를 부르지 않게).

## 영향 받는 곳

FakeOAuthProviderController, SocialClientRegistrations, local-fake 프로필

## 일부 결정

2번(redirect_uri 검사)은 결정 20261218-auth-login-hardening 6번으로 정했다(다르면 400, Location 없음). 1·3번은 미결이다.

## 해소

결정 20261218-auth-logout-relogin-fake (PM 답변 2026-12-18).
