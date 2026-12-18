# 간편 로그인

네이버, 카카오 간편로그인

## 구성
| 프로필 | 폴더 | 테스트 | 빌드(CI) | 실행 |
|---|---|---|---|---|
| backend | `backend` | `./gradlew test` | `./gradlew build` | `./gradlew bootRun` |
| web | `frontend/web` | `npm test` | `npm test && npm run build` | `npm run dev` |

## 환경변수
백엔드 키·DB 설정은 환경변수로만 준다. 값은 저장소에 넣지 않는다. 표와 주의 사항: [project-docs/guide/env.md](project-docs/guide/env.md)

| 이름 | 필수 | 기본값 | 설명 |
|---|---|---|---|
| `KAKAO_CLIENT_ID` / `KAKAO_CLIENT_SECRET` / `KAKAO_REDIRECT_URI` | 카카오 로그인 사용 시 `KAKAO_CLIENT_ID` 필수 | 빈 값 / 빈 값 / `http://localhost:5173/api/auth/oauth2/callback/kakao` | ID 가 비면 카카오 로그인이 꺼진다. Secret 은 선택. 카카오 콘솔 동의 항목에 닉네임을 설정한다(scope 는 `profile_nickname` 하나) |
| `NAVER_CLIENT_ID` / `NAVER_CLIENT_SECRET` / `NAVER_REDIRECT_URI` | 네이버 로그인 사용 시 필수(2차) | 빈 값 / 빈 값 / `http://localhost:5173/api/auth/oauth2/callback/naver` | 1차에는 쓰지 않는다 |
| `SPRING_DATASOURCE_URL` / `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | 실행 시 필수 | 없음 | PostgreSQL 접속 |
| `SPRING_PROFILES_ACTIVE` | 아니오 | 없음 | `local`·`local-fake`(로컬 전용, Swagger UI 켜짐). `local-fake`면 키 없이 가짜 공급자로 로그인 |

실제 카카오 로그인 전 카카오 개발자 콘솔 설정(로그인 Redirect URI, 동의항목, 오류 문구별 원인): [env.md 카카오 개발자 콘솔 설정](project-docs/guide/env.md#카카오-개발자-콘솔-설정)

## 인증 경로 (Spring Security 필터, OpenAPI 문서에 없음)
| 메서드 | 경로 | 설명 | 응답 |
|---|---|---|---|
| GET | `/api/auth/oauth2/authorization/kakao` | 카카오 로그인 시작. 공급자 인가 화면으로 보낸다 | 302 → 카카오 인가 주소(`local-fake`면 `/api/fake-oauth/authorize`). 키가 비면 302 → `/login?error=PROVIDER_DISABLED`. 설정되지 않은 공급자는 404 |
| GET | `/api/auth/oauth2/callback/kakao` | 공급자 콜백(code·state). 로그인 처리 | 성공 302 → `/`(세션 쿠키 발급). 실패 302 → `/login?error=<오류 코드>`. 설정되지 않은 공급자는 404 |
| POST | `/api/auth/logout` | 로그아웃. 쿠키 `XSRF-TOKEN` 값을 헤더 `X-XSRF-TOKEN`으로 보낸다 | 204(미로그인이어도 CSRF 가 맞으면 204). CSRF 없음·불일치 403 |

그 밖의 API(`/api/me`, `/api/health`)는 `local`·`local-fake` 프로필의 Swagger UI(`/swagger-ui.html`)에서 본다. 오류 코드는 결정 `20261218-auth-screens-errors`.

## 시작하기
1. 팀원 설정: [project-docs/guide/team-setup.md](project-docs/guide/team-setup.md) (team-tdd 플러그인, gh)
2. 개발 방식: [project-docs/guide/dev-workflow.md](project-docs/guide/dev-workflow.md) — 스텁 → 테스트 → 구현, 역할 세션
3. 규칙: [CLAUDE.md](CLAUDE.md)
4. 기준 문서 원본: [project-docs/specs/](project-docs/specs/README.md) 에 커밋한다
