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
- 카카오 콘솔 동의 항목에 닉네임(`profile_nickname`)을 설정한다(필수). 앱은 scope 로 `profile_nickname` 하나만 요청한다. 콘솔에 설정하지 않은 항목을 요청하면 카카오가 인가 화면에서 거절한다(결정 20261218-auth-kakao-scope-nickname-only).
