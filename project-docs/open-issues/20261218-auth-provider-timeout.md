---
title: 카카오 토큰·사용자 정보 요청의 시간 제한(연결·응답 대기) 값
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 해소
---

## 확인할 것

1. 백엔드가 카카오 토큰 엔드포인트(`https://kauth.kakao.com/oauth/token`)와 사용자 정보 엔드포인트(`https://kapi.kakao.com/v2/user/me`)를 부를 때 연결 시간 제한과 응답 대기 시간 제한을 몇 초로 두는가.
2. 시간 제한 값을 환경변수·설정으로 바꿀 수 있게 하는가.

결정 20261218-auth-screens-errors 는 "시간 초과"를 `PROVIDER_ERROR`로 보낸다고 정했지만, 시간 제한 값은 정하지 않았다.

## 지금 상태

시간 제한을 따로 두지 않았다. Spring Security 기본 HTTP 클라이언트 설정을 그대로 쓴다(`RestClientAuthorizationCodeTokenResponseClient`, `DefaultOAuth2UserService`).
공급자 호출이 실패하면(통신 오류 포함) `SocialAccessTokenResponseClient`·`SocialUserInfoClient`가 `PROVIDER_ERROR`로 바꾼다. 다만 시간 제한이 없어서 공급자가 응답하지 않으면 요청이 오래 기다릴 수 있다. 값을 가정해 정하지 않았다.

## 선택지

- A. 고정 값(예: 연결 5초, 응답 10초)을 코드에 둔다: 간단하다. 운영 중에는 바꾸기 어렵다.
- B. 설정(`app.oauth.http.*`)으로 두고 기본값을 정한다: 환경마다 바꿀 수 있다. 설정 항목이 늘어난다.

## 영향 받는 곳

backend `SocialAccessTokenResponseClient`, `SocialUserInfoClient`, `application.yml`, `project-docs/guide/env.md`(설정으로 두면)

## 해소

결정 20261218-auth-provider-timeout (PM 답변 2026-12-18, 선택지 B).
