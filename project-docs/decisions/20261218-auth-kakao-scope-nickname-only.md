---
title: 카카오 scope 는 profile_nickname 하나, 이메일은 요청하지 않는다(member.email 은 늘 null)
date: 2026-12-18
area: auth
ids: [AU1, AU1.2]
status: 확정
replaces: []
resolves: []
---

## 결정

- 카카오 인가 요청의 scope 는 `profile_nickname` 하나다. `account_email`은 요청하지 않는다.
- 그래서 카카오 회원의 `member.email`은 늘 null 이다. 사용자 정보 응답에서 이메일을 읽는 매핑(`kakao_account.email`)과 `member.email` 컬럼, `/api/me`의 `email`(없으면 null)은 그대로 둔다. DB·API 모양은 바뀌지 않는다.
- 이메일이 필요해지면 카카오 콘솔에서 이메일 동의 항목을 설정하는 일과 scope 에 `account_email`을 다시 넣는 일을 함께 하고, 새 결정으로 남긴다(후속).
- 카카오 콘솔 동의 항목에는 닉네임(`profile_nickname`)을 설정해야 한다. scope 에 넣는 항목은 콘솔에 설정된 동의 항목이어야 한다.

이 결정은 결정 20261218-auth-login-hardening 5번의 scope 문장(`profile_nickname`, `account_email` 두 개)과 결정 20261218-auth-scope-member 의 수집 항목(이메일 선택)을 바꾼다. 두 결정의 나머지는 그대로다.

## 이유

실제 카카오 로그인 확인(2026-12-18)에서 카카오가 인가 단계에서 요청을 거절했다. 화면 문구는 "설정하지 않은 카카오 로그인 동의 항목을 포함해 인가 코드를 요청했습니다. 설정하지 않은 동의 항목: account_email"이었다. 콘솔에 이메일 동의 항목을 설정하거나 scope 에서 빼는 두 안 가운데 오너가 scope 에서 빼는 안을 골랐다(2026-12-18, PM 전달). 1차 화면은 닉네임만 보여 주고 이메일을 쓰는 기능이 없다.

## 영향

backend `SocialClientRegistrations`(카카오 scope), 카카오 설정 테스트. 화면은 닉네임만 보여 주므로 바뀌지 않는다. 미결 20261218-auth-data-retention(보관 항목), 2차 네이버 이메일 수집(미결 20261218-auth-naver-email).

## 관련

20261218-auth-login-hardening, 20261218-auth-scope-member, 미결 20261218-auth-naver-email, 미결 20261218-auth-data-retention
