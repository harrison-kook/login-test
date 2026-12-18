// 인증 API(결정 20261218-auth-oauth-flow, 20261218-auth-session).

/** 카카오 로그인 시작 주소(백엔드가 공급자로 보낸다). */
export const KAKAO_LOGIN_URL = '/api/auth/oauth2/authorization/kakao';

const XSRF_COOKIE = 'XSRF-TOKEN';
const XSRF_HEADER = 'X-XSRF-TOKEN';

/** 쿠키 원값. 없으면 null. */
function readCookie(name) {
  for (const part of document.cookie.split(';')) {
    const eq = part.indexOf('=');
    if (eq < 0) continue;
    if (part.slice(0, eq).trim() === name) {
      return part.slice(eq + 1).trim();
    }
  }
  return null;
}

/**
 * 로그인한 회원 정보(GET /api/me).
 * @returns {Promise<{memberId:number, nickname:string, email:(string|null)} | null>} 미로그인(401)이면 null
 * @throws 그 밖의 응답 오류
 */
export async function fetchMe() {
  const response = await fetch('/api/me', { method: 'GET', headers: { Accept: 'application/json' } });
  if (response.status === 401) {
    return null;
  }
  if (!response.ok) {
    throw new Error(`GET /api/me ${response.status}`);
  }
  return response.json();
}

/**
 * 로그아웃(POST /api/auth/logout, 성공 204). 쿠키 XSRF-TOKEN 값을 X-XSRF-TOKEN 헤더로 보낸다.
 * 쿠키가 없으면 헤더 없이 보낸다.
 * @throws 204 가 아닌 응답(403 등)·네트워크 오류
 */
export async function logout() {
  const headers = {};
  const token = readCookie(XSRF_COOKIE);
  if (token) {
    headers[XSRF_HEADER] = token;
  }
  const response = await fetch('/api/auth/logout', { method: 'POST', headers });
  if (response.status !== 204) {
    throw new Error(`POST /api/auth/logout ${response.status}`);
  }
}
