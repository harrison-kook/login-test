---
title: 로그아웃 응답 204·실패 시 홈 오류, 재로그인은 저장값 유지·닉네임 검사는 가입 때만, 카카오 응답 경계, local-fake 가짜 공급자
date: 2026-12-18
area: auth
ids: [AU1, AU1.2, AU1.3]
status: 확정
replaces: []
resolves: [20261218-auth-logout-response, 20261218-auth-relogin-profile-update, 20261218-auth-kakao-attribute-edge, 20261218-auth-local-fake-flow]
---

## 결정

로그아웃(AU1.3)
1. `POST /api/auth/logout` 성공은 204 No Content 다. 미로그인이어도 CSRF 토큰이 맞으면 204 다(멱등). 프런트는 204 를 받으면 `/login`으로 간다.
2. 로그아웃 요청이 실패하면(403·네트워크 오류 등) 홈에 머물고 오류 문구를 보여 준다(문구 글은 미결 20261218-auth-error-messages).
3. 프런트에 `XSRF-TOKEN` 쿠키가 없으면 헤더 없이 보내고, 403 을 받으면 2와 같이 처리한다.

재로그인
4. 이미 연결된 공급자 계정으로 다시 로그인하면 닉네임·이메일은 갱신하지 않고 가입 때 값을 유지한다. 최근 로그인 일시만 바꾼다.
5. 닉네임 필수(MISSING_REQUIRED_ATTRIBUTE)는 **첫 로그인(가입)에만** 적용한다. 재로그인 때 공급자가 닉네임을 주지 않아도(동의 철회 등) 실패시키지 않고 저장된 닉네임으로 로그인시킨다. (결정 20261218-auth-scope-member 의 "닉네임을 받지 못하면 로그인 실패"를 첫 로그인으로 좁힌다.)

카카오 사용자 정보(AU1.2)
6. 닉네임은 `kakao_account.profile.nickname`만 쓴다. `properties.nickname`으로 대신하지 않는다. 앞뒤 공백을 지운 값을 쓰고, 지운 뒤 비어 있으면 닉네임이 없는 것으로 본다(첫 로그인이면 MISSING_REQUIRED_ATTRIBUTE, 재로그인이면 5대로 저장값).
7. 응답에 `id`가 없으면 PROVIDER_ERROR 다.

local-fake 가짜 공급자
8. local-fake 프로필에서 가짜 code 교환(토큰)과 사용자 정보 조회는 앱 안에서 네트워크 없이 처리한다.
9. 가짜 사용자는 하나로 고정한다: 공급자 사용자 ID `local-fake-1`, 닉네임 `로컬 사용자`, 이메일 없음.
10. local-fake 프로필이면 `KAKAO_CLIENT_ID`가 있어도 늘 가짜 공급자를 쓴다(실제 카카오를 부르지 않는다).

## 이유

PM 답변(2026-12-18). 1·3·4·6~10 은 미결 초안의 추천안 그대로다. 5 는 추천(재로그인도 MISSING)과 다르게 정했다: 이미 가입한 사용자가 카카오에서 닉네임 동의를 철회하면 로그인이 막히는데, 재로그인에서는 닉네임을 쓰지 않으니 막을 이유가 없다.

## 영향

backend `KakaoProfileMapper`(닉네임 없음을 바로 실패로 보지 않음), `MemberService`·`SocialOAuth2UserService`(가입 때만 닉네임 검사), 로그아웃 응답, local-fake 설정. frontend `HomePage`·`api/auth.js`(로그아웃 실패 처리).

## 관련

20261218-auth-scope-member, 20261218-auth-login-hardening, 20261218-auth-oauth-flow, 미결 20261218-auth-error-messages
