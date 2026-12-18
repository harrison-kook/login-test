# 환경변수

> 인증 경로(로그인 시작·콜백·로그아웃) 표는 [README](../../README.md#인증-경로-spring-security-필터-openapi-문서에-없음)에 있다.

백엔드(`backend`)가 읽는 환경변수다. **값은 저장소·문서·커밋·MR 에 쓰지 않는다.** 키는 각자 PC 의 사용자 환경변수로 직접 넣는다(Windows: 시스템 속성 → 환경 변수 → 사용자 변수. 넣은 뒤 터미널·IDE 를 다시 연다).

공급자 키 변수 이름은 오너의 simplelogin 프로젝트와 같다. 같은 키를 두 프로젝트에서 그대로 쓴다(결정 `20261218-auth-oauth-flow`).

| 이름 | 필수 | 기본값 | 설명 |
|---|---|---|---|
| `KAKAO_CLIENT_ID` | 카카오 로그인 사용 시 필수 | 빈 값 | 카카오 REST API 키. 비어 있으면 카카오 로그인이 꺼진다(로그인 화면에 `PROVIDER_DISABLED` 안내, 시작 때 경고 로그) |
| `KAKAO_CLIENT_SECRET` | 아니오 | 빈 값 | 카카오 Client Secret. 카카오 콘솔에서 사용으로 켠 경우에만 넣는다 |
| `KAKAO_REDIRECT_URI` | 아니오 | `http://localhost:5173/api/auth/oauth2/callback/kakao` | 카카오 콜백 URI. 로컬은 Vite 개발 서버(5173)를 거친다. 경로는 `/api/auth/oauth2/callback/kakao`를 유지한다 |
| `NAVER_CLIENT_ID` | 네이버 로그인 사용 시 필수(2차) | 빈 값 | 네이버 Client ID. 1차에는 쓰지 않는다 |
| `NAVER_CLIENT_SECRET` | 네이버 로그인 사용 시 필수(2차) | 빈 값 | 네이버 Client Secret. 1차에는 쓰지 않는다 |
| `NAVER_REDIRECT_URI` | 아니오 | `http://localhost:5173/api/auth/oauth2/callback/naver` | 네이버 콜백 URI(2차) |
| `SPRING_DATASOURCE_URL` | 실행 시 필수 | 없음 | PostgreSQL JDBC URL (Spring Boot 표준 변수) |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | 실행 시 필수 | 없음 | DB 계정 (Spring Boot 표준 변수) |
| `SPRING_PROFILES_ACTIVE` | 아니오 | 없음 | `local`: 로컬 개발(실제 키 사용). `local-fake`: 카카오 키 없이 가짜 공급자로 로그인. 두 프로필에서만 Swagger UI(`/swagger-ui.html`)·`/v3/api-docs`가 켜진다(로컬 개발 전용) |
| `APP_OAUTH_HTTP_CONNECT_TIMEOUT` | 아니오 | `5s` | 공급자(카카오) 토큰·사용자 정보 호출의 연결 시간 제한 |
| `APP_OAUTH_HTTP_READ_TIMEOUT` | 아니오 | `10s` | 공급자 호출의 응답 대기 시간 제한. 넘기면 로그인 화면에 `PROVIDER_ERROR` |
| `BACKEND_URL` | 아니오 | `http://localhost:8080` | 프런트 개발 서버(`npm run dev`)가 `/api`를 넘길 백엔드 주소 |

## 주의
- 운영 프로필(`SPRING_PROFILES_ACTIVE`)에 `local-fake`를 넣지 않는다. 켜져 있으면 앱 시작 때 "가짜 공급자 사용 중, 운영 금지" 경고 로그가 남는다. `local`도 로컬 개발 전용이다(API 문서가 열린다).
- 로컬 개발 브라우저는 Chrome·Edge·Firefox 를 쓴다. 세션 쿠키가 Secure 라서, http://localhost 에서 Safari 는 쿠키를 버릴 수 있다.
- `KAKAO_REDIRECT_URI`·`NAVER_REDIRECT_URI`를 **사용자 환경변수로 넣으면** simplelogin 과 login-test 가 같은 값을 읽는다. 두 프로젝트의 콜백 경로가 다르므로(simplelogin `http://localhost:8080/login/oauth2/callback/{provider}`) 이 두 변수는 사용자 환경변수로 넣지 말고 기본값을 쓰거나, 띄우는 터미널에서만 준다.
- 카카오·네이버 개발자 콘솔에는 위 콜백 URI 를 Redirect URI 로 등록해야 한다(simplelogin 콜백과 함께 등록할 수 있다).
- 카카오 콘솔 동의 항목·Redirect URI 설정은 아래 "카카오 개발자 콘솔 설정"을 따른다.

## 카카오 개발자 콘솔 설정

실제 카카오 키로 로그인하려면(기본·`local` 프로필) 카카오 개발자 콘솔에서 아래를 맞춘다. 키 값은 저장소·문서에 쓰지 않는다.

1. **로그인 Redirect URI**: `http://localhost:5173/api/auth/oauth2/callback/kakao`를 등록한다(`KAKAO_REDIRECT_URI` 기본값과 정확히 같아야 한다).
   - 메뉴 경로: [카카오 개발자 콘솔] > [내 애플리케이션] > 해당 앱 > 앱 > 플랫폼 키 > REST API 키 > 리다이렉트 URI
   - ⚠ 카카오 로그인 > 고급의 "로그아웃 리다이렉트 URI"는 다른 칸이다. 여기에 넣지 않는다(2번).
2. **로그아웃 리다이렉트 URI는 다른 칸이다**: 카카오 로그인 > 고급의 "로그아웃 리다이렉트 URI"에는 위 콜백 주소를 넣지 않는다. 이 앱은 카카오 로그아웃을 쓰지 않는다. 첫 실제 로그인 확인(2026-12-18) 때 콜백 주소를 이 칸에 넣어 로그인 Redirect URI 가 등록되지 않은 일이 있었다.
3. **동의항목**: 닉네임(`profile_nickname`)만 설정한다. 이메일(`account_email`)은 요청하지 않는다(결정 20261218-auth-kakao-scope-nickname-only). 앱이 scope 에 넣는 항목은 콘솔에 설정된 동의항목이어야 한다.
4. **오류 문구별 원인**(카카오 인가 화면에 나온다. 이때는 우리 서버 콜백까지 오지 않아 서버 로그에 남지 않는다)

   | 카카오 화면 문구 | 원인 | 할 일 |
   |---|---|---|
   | "설정하지 않은 카카오 로그인 동의 항목을 포함해 인가 코드를 요청했습니다…" | 콘솔 동의항목과 앱 scope 가 맞지 않는다 | 동의항목에 닉네임을 설정했는지 본다. scope 를 바꿨다면 콘솔 동의항목도 함께 맞춘다 |
   | "등록하지 않은 리다이렉트 URI…" | 로그인 Redirect URI 칸에 등록하지 않았거나 오타가 있다(로그아웃 리다이렉트 URI 칸에 넣은 경우 포함) | 1번 주소를 로그인 Redirect URI 칸에 정확히 등록한다 |

5. **`KAKAO_REDIRECT_URI`는 사용자 환경변수로 넣지 않는다**: simplelogin 과 값이 섞인다(위 "주의" 참고). 기본값을 쓰거나 띄우는 터미널에서만 준다.
