---
title: 카카오 사용자 정보의 빈 닉네임·다른 위치의 닉네임·ID 누락 처리
date: 2026-12-18
area: auth
ids: [AU1.2]
status: 해소
---

## 확인할 것

1. 닉네임이 빈 문자열("")이거나 공백만 있으면 "닉네임을 받지 못함"(MISSING_REQUIRED_ATTRIBUTE)으로 보는가.
2. `kakao_account.profile.nickname`이 없고 `properties.nickname`(카카오 예전 응답 위치)만 있으면 그 값을 쓰는가.
3. 응답에 `id`가 없으면 어떤 오류 코드인가(PROVIDER_ERROR·UNKNOWN).

## 지금 상태

테스트는 `kakao_account.profile.nickname`이 없거나 null 일 때 MISSING_REQUIRED_ATTRIBUTE 만 본다. 위 항목은 테스트하지 않았다(가정해 정하지 않음).

## 선택지

- 1: 빈 값·공백도 없음으로 본다(DB nickname NOT NULL 이지만 빈 문자열은 들어갈 수 있다).
- 2: 현재 위치(`kakao_account.profile`)만 쓴다 / 예전 위치도 대체로 쓴다.

## 추천(PM 확인 전, 2026-12-18 지휘 세션 작성)

1. 빈 문자열·공백만 있는 닉네임도 MISSING_REQUIRED_ATTRIBUTE 로 본다. 앞뒤 공백은 저장하기 전에 지운다.
2. 현재 위치(`kakao_account.profile.nickname`)만 쓴다. `properties.nickname`은 카카오가 예전 방식으로 두는 값이라 대체로 쓰지 않는다(simplelogin 도 현재 위치만 쓴다).
3. `id`가 없으면 공급자 응답이 잘못된 것이므로 PROVIDER_ERROR.

## 영향 받는 곳

AU1.2 KakaoProfileMapper, member.nickname

## 해소

결정 20261218-auth-logout-relogin-fake (PM 답변 2026-12-18).
