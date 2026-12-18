import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, test, vi } from 'vitest';
import HomePage from './HomePage.jsx';
import { fetchMe, logout } from '../api/auth.js';
import { navigate } from '../navigation.js';
import { LOGOUT_FAILED_MESSAGE } from '../auth/errorMessages.js';

// 홈 / (결정 20261218-auth-screens-errors, 20261218-auth-session).
// 로그인 회원의 닉네임과 로그아웃 버튼. 미로그인(/api/me 401 → fetchMe null)이면 /login 으로,
// 로그아웃하면 /login 으로 간다. 서버 경계(api/auth.js)와 페이지 이동(navigation.js)은 테스트 더블이다.
vi.mock('../api/auth.js', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchMe: vi.fn(),
  logout: vi.fn(),
}));
vi.mock('../navigation.js', () => ({ navigate: vi.fn() }));

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

const ME = { memberId: 7, nickname: '카카오회원', email: null };

async function findMain() {
  return within(await screen.findByRole('main'));
}

async function tabTo(user, element, max = 10) {
  for (let i = 0; i < max && document.activeElement !== element; i += 1) {
    await user.tab();
  }
  expect(document.activeElement).toBe(element);
}

describe('HomePage', () => {
  // 정상
  test('로그인했으면 닉네임과 로그아웃 버튼을 보여 준다', async () => {
    fetchMe.mockResolvedValue(ME);
    render(<HomePage />);

    const main = await findMain();
    expect(await main.findByText(ME.nickname, { exact: false })).toBeTruthy();
    expect(await main.findByRole('button', { name: '로그아웃' })).toBeTruthy();
    expect(navigate).not.toHaveBeenCalled();
  });

  test('로그아웃 버튼을 누르면 로그아웃한 뒤 로그인 화면으로 간다', async () => {
    const user = userEvent.setup();
    const order = [];
    fetchMe.mockResolvedValue(ME);
    logout.mockImplementation(async () => {
      order.push('logout');
    });
    navigate.mockImplementation((path) => {
      order.push(`navigate:${path}`);
    });
    render(<HomePage />);
    const main = await findMain();

    await user.click(await main.findByRole('button', { name: '로그아웃' }));

    await waitFor(() => expect(order).toEqual(['logout', 'navigate:/login']));
  });

  test('키보드(Tab, Enter)로도 로그아웃할 수 있다', async () => {
    const user = userEvent.setup();
    fetchMe.mockResolvedValue(ME);
    logout.mockResolvedValue(undefined);
    render(<HomePage />);
    const main = await findMain();
    const button = await main.findByRole('button', { name: '로그아웃' });

    await tabTo(user, button);
    await user.keyboard('{Enter}');

    await waitFor(() => expect(navigate).toHaveBeenCalledWith('/login'));
    expect(logout).toHaveBeenCalledTimes(1);
  });

  // 오류: 로그아웃 실패(403·네트워크 오류·쿠키 없음 403 은 모두 logout() 예외로 온다)
  test('로그아웃이 실패하면 홈에 머물고 로그아웃 실패 문구를 보여 준다', async () => {
    const user = userEvent.setup();
    fetchMe.mockResolvedValue(ME);
    logout.mockRejectedValue(new Error('403'));
    render(<HomePage />);
    const main = await findMain();

    await user.click(await main.findByRole('button', { name: '로그아웃' }));

    expect(await main.findByText(LOGOUT_FAILED_MESSAGE)).toBeTruthy();
    expect(navigate).not.toHaveBeenCalled();
    expect(main.getByText(ME.nickname, { exact: false })).toBeTruthy();
    expect(main.getByRole('button', { name: '로그아웃' })).toBeTruthy();
  });

  test('로그아웃 전에는 로그아웃 실패 문구가 없다', async () => {
    fetchMe.mockResolvedValue(ME);
    render(<HomePage />);
    const main = await findMain();

    await main.findByRole('button', { name: '로그아웃' });

    expect(main.queryByText(LOGOUT_FAILED_MESSAGE)).toBeNull();
  });

  // 권한: 미로그인
  test('미로그인이면 로그인 화면으로 보내고 로그아웃 버튼을 보여 주지 않는다', async () => {
    fetchMe.mockResolvedValue(null);
    render(<HomePage />);

    await waitFor(() => expect(navigate).toHaveBeenCalledWith('/login'));
    expect(screen.queryByRole('button', { name: '로그아웃' })).toBeNull();
  });
});
