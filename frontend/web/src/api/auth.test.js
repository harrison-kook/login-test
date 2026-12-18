import { afterEach, beforeEach, describe, expect, test, vi } from 'vitest';
import { fetchMe, logout } from './auth.js';

// 인증 API(결정 20261218-auth-oauth-flow, 20261218-auth-session). 네트워크 경계(fetch)는 테스트 더블이다.

const XSRF_VALUE = '1f0c6a52-6b0e-4c7e-9d36-6f2f8b1a9c11';

function jsonResponse(status, body) {
  return new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

function setCookie(cookie) {
  document.cookie = `${cookie}; path=/`;
}

function clearCookie(name) {
  document.cookie = `${name}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT`;
}

function requestOf(fetchMock) {
  expect(fetchMock).toHaveBeenCalledTimes(1);
  const [url, init = {}] = fetchMock.mock.calls[0];
  return {
    url: String(url),
    method: (init.method ?? 'GET').toUpperCase(),
    headers: new Headers(init.headers),
  };
}

let fetchMock;

beforeEach(() => {
  fetchMock = vi.fn();
  vi.stubGlobal('fetch', fetchMock);
});

afterEach(() => {
  vi.unstubAllGlobals();
  clearCookie('XSRF-TOKEN');
  clearCookie('other');
});

describe('fetchMe', () => {
  test('로그인했으면 GET /api/me 의 회원 정보를 준다', async () => {
    const me = { memberId: 7, nickname: '카카오회원', email: 'kakao-7@example.com' };
    fetchMock.mockResolvedValue(jsonResponse(200, me));

    await expect(fetchMe()).resolves.toEqual(me);

    const req = requestOf(fetchMock);
    expect(req.url).toBe('/api/me');
    expect(req.method).toBe('GET');
  });

  test('이메일이 없는 회원이면 email 은 null', async () => {
    const me = { memberId: 8, nickname: '이메일없음', email: null };
    fetchMock.mockResolvedValue(jsonResponse(200, me));

    await expect(fetchMe()).resolves.toEqual(me);
  });

  test('미로그인(401)이면 null', async () => {
    fetchMock.mockResolvedValue(jsonResponse(401));

    await expect(fetchMe()).resolves.toBeNull();
  });

  test('그 밖의 응답 오류(500)면 예외', async () => {
    fetchMock.mockResolvedValue(jsonResponse(500));

    await expect(fetchMe()).rejects.toBeTruthy();
    expect(requestOf(fetchMock).url).toBe('/api/me');
  });
});

describe('logout', () => {
  test('POST /api/auth/logout 에 쿠키 XSRF-TOKEN 값을 X-XSRF-TOKEN 헤더로 보낸다', async () => {
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await logout();

    const req = requestOf(fetchMock);
    expect(req.url).toBe('/api/auth/logout');
    expect(req.method).toBe('POST');
    expect(req.headers.get('X-XSRF-TOKEN')).toBe(XSRF_VALUE);
  });

  test('다른 쿠키가 함께 있어도 XSRF-TOKEN 값만 보낸다', async () => {
    setCookie('other=1');
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await logout();

    expect(requestOf(fetchMock).headers.get('X-XSRF-TOKEN')).toBe(XSRF_VALUE);
  });

  // 성공은 204 뿐(결정 20261218-auth-logout-relogin-fake)
  test('성공 응답(204)이면 정상 종료', async () => {
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await expect(logout()).resolves.toBeUndefined();
  });

  test('204 가 아닌 응답(200)이면 예외', async () => {
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockResolvedValue(new Response(null, { status: 200 }));

    await expect(logout()).rejects.toBeTruthy();
    expect(requestOf(fetchMock).url).toBe('/api/auth/logout');
  });

  test('응답 오류(403, CSRF 거부)면 예외', async () => {
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockResolvedValue(new Response(null, { status: 403 }));

    await expect(logout()).rejects.toBeTruthy();
    expect(requestOf(fetchMock).url).toBe('/api/auth/logout');
  });

  test('네트워크 오류면 예외', async () => {
    setCookie(`XSRF-TOKEN=${XSRF_VALUE}`);
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(logout()).rejects.toBeTruthy();
    expect(requestOf(fetchMock).url).toBe('/api/auth/logout');
  });

  // 경계: 쿠키 없음
  test('XSRF-TOKEN 쿠키가 없으면 X-XSRF-TOKEN 헤더 없이 POST 를 보낸다', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }));

    await logout();

    const req = requestOf(fetchMock);
    expect(req.url).toBe('/api/auth/logout');
    expect(req.method).toBe('POST');
    expect(req.headers.has('X-XSRF-TOKEN')).toBe(false);
  });

  test('XSRF-TOKEN 쿠키가 없어 403 을 받으면 예외', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 403 }));

    await expect(logout()).rejects.toBeTruthy();
    expect(requestOf(fetchMock).headers.has('X-XSRF-TOKEN')).toBe(false);
  });
});
