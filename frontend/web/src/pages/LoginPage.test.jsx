import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, test, vi } from 'vitest';
import LoginPage from './LoginPage.jsx';
import { KAKAO_LOGIN_URL } from '../api/auth.js';
import { ERROR_MESSAGES } from '../auth/errorMessages.js';
import { navigate } from '../navigation.js';

// 로그인 화면 /login (결정 20261218-auth-screens-errors, 20261218-auth-scope-member).
// 카카오 로그인 버튼만(1차에 네이버 버튼 없음), 실패는 오류 코드별 문구. 문구는 ERROR_MESSAGES 상수 기준.
vi.mock('../navigation.js', () => ({ navigate: vi.fn() }));

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

const KAKAO_BUTTON = { name: /카카오.*로그인/ };

function main() {
  return within(screen.getByRole('main'));
}

async function tabTo(user, element, max = 10) {
  for (let i = 0; i < max && document.activeElement !== element; i += 1) {
    await user.tab();
  }
  expect(document.activeElement).toBe(element);
}

describe('LoginPage', () => {
  // 정상
  test('카카오 로그인 버튼을 누르면 카카오 로그인 시작 주소로 이동한다', async () => {
    const user = userEvent.setup();
    render(<LoginPage />);

    await user.click(main().getByRole('button', KAKAO_BUTTON));

    expect(navigate).toHaveBeenCalledWith(KAKAO_LOGIN_URL);
  });

  test('키보드(Tab, Enter)로도 카카오 로그인을 시작할 수 있다', async () => {
    const user = userEvent.setup();
    render(<LoginPage />);
    const button = main().getByRole('button', KAKAO_BUTTON);

    await tabTo(user, button);
    await user.keyboard('{Enter}');

    expect(navigate).toHaveBeenCalledWith(KAKAO_LOGIN_URL);
  });

  // 경계: 1차 범위
  test('1차에는 네이버 로그인 버튼이 없다', () => {
    render(<LoginPage />);

    expect(main().queryByRole('button', { name: /네이버/ })).toBeNull();
    expect(main().queryByRole('link', { name: /네이버/ })).toBeNull();
  });

  test('오류 코드가 없으면 오류 문구를 보여 주지 않는다', () => {
    render(<LoginPage errorCode={null} />);

    for (const message of Object.values(ERROR_MESSAGES)) {
      expect(main().queryByText(message)).toBeNull();
    }
  });

  // 오류: 코드별 문구
  test.each(Object.keys(ERROR_MESSAGES))('오류 코드 %s 면 그 문구를 보여 준다', (code) => {
    render(<LoginPage errorCode={code} />);

    expect(main().getByText(ERROR_MESSAGES[code])).toBeTruthy();
  });

  test('모르는 오류 코드면 UNKNOWN 문구를 보여 준다', () => {
    render(<LoginPage errorCode="SOMETHING_NEW" />);

    expect(main().getByText(ERROR_MESSAGES.UNKNOWN)).toBeTruthy();
  });

  test('오류가 있어도 카카오 로그인 버튼으로 다시 시도할 수 있다', async () => {
    const user = userEvent.setup();
    render(<LoginPage errorCode="ACCESS_DENIED" />);

    await user.click(main().getByRole('button', KAKAO_BUTTON));

    expect(navigate).toHaveBeenCalledWith(KAKAO_LOGIN_URL);
  });
});

// 접근성(결정 20261218-auth-a11y-and-review-nits 1~3). 제목 글은 정하지 않아 확인하지 않는다.
describe('LoginPage 접근성', () => {
  const SKIP_LINK = { name: '본문 바로가기' };

  test('Tab 한 번이면 첫 포커스가 본문 바로가기 링크다', async () => {
    const user = userEvent.setup();
    render(<LoginPage />);

    await user.tab();

    expect(document.activeElement).toBe(screen.getByRole('link', SKIP_LINK));
  });

  test.each([
    ['Enter', async (user) => user.keyboard('{Enter}')],
    ['클릭', async (user) => user.click(screen.getByRole('link', SKIP_LINK))],
  ])('본문 바로가기를 %s 로 누르면 본문(main)으로 포커스가 간다', async (_how, press) => {
    const user = userEvent.setup();
    render(<LoginPage />);
    await user.tab();
    expect(document.activeElement).toBe(screen.getByRole('link', SKIP_LINK));

    await press(user);

    expect(screen.getByRole('main').contains(document.activeElement)).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });

  test('level 1 제목이 정확히 하나 있다', () => {
    render(<LoginPage />);

    expect(screen.getAllByRole('heading', { level: 1 })).toHaveLength(1);
  });

  test.each(Object.keys(ERROR_MESSAGES))('오류 코드 %s 문구는 role=alert 로 보인다', (code) => {
    render(<LoginPage errorCode={code} />);

    expect(main().getByRole('alert').textContent).toContain(ERROR_MESSAGES[code]);
  });

  test('모르는 오류 코드의 UNKNOWN 문구도 role=alert 로 보인다', () => {
    render(<LoginPage errorCode="SOMETHING_NEW" />);

    expect(main().getByRole('alert').textContent).toContain(ERROR_MESSAGES.UNKNOWN);
  });

  test('오류 코드가 없으면 alert 가 없다', () => {
    render(<LoginPage errorCode={null} />);

    expect(screen.queryByRole('alert')).toBeNull();
  });
});
