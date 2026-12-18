import { cleanup, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, describe, expect, test, vi } from 'vitest';
import App from './App.jsx';
import { fetchMe } from './api/auth.js';
import { ERROR_MESSAGES } from './auth/errorMessages.js';
import { navigate } from './navigation.js';

// 경로별 화면(결정 20261218-auth-screens-errors): /login → 로그인 화면(쿼리 error 를 오류 코드로), 그 밖 → 홈.
vi.mock('./api/auth.js', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchMe: vi.fn(),
  logout: vi.fn(),
}));
vi.mock('./navigation.js', () => ({ navigate: vi.fn() }));

function visit(pathWithQuery) {
  window.history.pushState({}, '', pathWithQuery);
}

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
  visit('/');
});

describe('App 경로', () => {
  test('/login 이면 카카오 로그인 버튼이 있는 로그인 화면', () => {
    visit('/login');
    render(<App />);

    const main = within(screen.getByRole('main'));
    expect(main.getByRole('button', { name: /카카오.*로그인/ })).toBeTruthy();
    for (const message of Object.values(ERROR_MESSAGES)) {
      expect(main.queryByText(message)).toBeNull();
    }
  });

  test('/login?error=<코드> 면 그 코드의 오류 문구를 보여 준다', () => {
    visit('/login?error=INVALID_STATE');
    render(<App />);

    expect(within(screen.getByRole('main')).getByText(ERROR_MESSAGES.INVALID_STATE)).toBeTruthy();
  });

  test('/login?error=<모르는 코드> 면 UNKNOWN 문구', () => {
    visit('/login?error=NOT_A_CODE');
    render(<App />);

    expect(within(screen.getByRole('main')).getByText(ERROR_MESSAGES.UNKNOWN)).toBeTruthy();
  });

  test('/ 이고 로그인했으면 홈에 닉네임을 보여 준다', async () => {
    fetchMe.mockResolvedValue({ memberId: 9, nickname: '홈회원', email: null });
    visit('/');
    render(<App />);

    const main = within(await screen.findByRole('main'));
    expect(await main.findByText('홈회원', { exact: false })).toBeTruthy();
  });

  test('/ 이고 미로그인이면 로그인 화면으로 보낸다', async () => {
    fetchMe.mockResolvedValue(null);
    visit('/');
    render(<App />);

    await waitFor(() => expect(navigate).toHaveBeenCalledWith('/login'));
  });
});
