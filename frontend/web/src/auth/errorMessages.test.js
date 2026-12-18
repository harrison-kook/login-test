import { describe, expect, test } from 'vitest';
import { ERROR_MESSAGES, messageFor } from './errorMessages.js';

// 오류 코드별 문구(결정 20261218-auth-screens-errors). 문구 글은 미결(20261218-auth-error-messages)이라
// 글을 테스트에 쓰지 않고 ERROR_MESSAGES 상수를 기준으로 본다.
const CODES = [
  'ACCESS_DENIED',
  'INVALID_STATE',
  'PROVIDER_ERROR',
  'MISSING_REQUIRED_ATTRIBUTE',
  'PROVIDER_DISABLED',
  'UNKNOWN',
];

describe('messageFor', () => {
  test.each(CODES)('%s 는 그 코드의 문구', (code) => {
    expect(ERROR_MESSAGES[code]).toBeTruthy();
    expect(messageFor(code)).toBe(ERROR_MESSAGES[code]);
  });

  test('모르는 코드면 UNKNOWN 문구', () => {
    expect(messageFor('SOMETHING_NEW')).toBe(ERROR_MESSAGES.UNKNOWN);
  });

  test.each([null, ''])('코드가 없으면(%j) null', (code) => {
    expect(messageFor(code)).toBeNull();
  });
});
