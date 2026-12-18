// 인증 API(결정 20261218-auth-oauth-flow, 20261218-auth-session).

/** 카카오 로그인 시작 주소(백엔드가 공급자로 보낸다). */
export const KAKAO_LOGIN_URL = '/api/auth/oauth2/authorization/kakao';

/**
 * 로그인한 회원 정보(GET /api/me).
 * @returns {Promise<{memberId:number, nickname:string, email:(string|null)} | null>} 미로그인(401)이면 null
 * @throws 그 밖의 응답 오류
 */
export async function fetchMe() {
  throw new Error('구현 전');
}

/**
 * 로그아웃(POST /api/auth/logout, 성공 204). 쿠키 XSRF-TOKEN 값을 X-XSRF-TOKEN 헤더로 보낸다.
 * 쿠키가 없으면 헤더 없이 보낸다.
 * @throws 204 가 아닌 응답(403 등)·네트워크 오류
 */
export async function logout() {
  throw new Error('구현 전');
}
