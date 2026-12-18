// 로그인 오류 코드별 문구(결정 20261218-auth-screens-errors).
// 문구는 초안이다 — 미결 20261218-auth-error-messages. 확정되면 이 상수만 바꾼다.
export const ERROR_MESSAGES = Object.freeze({
  ACCESS_DENIED: '카카오 로그인을 취소했습니다.',
  INVALID_STATE: '로그인 요청이 만료되었거나 올바르지 않습니다. 다시 시도해 주세요.',
  PROVIDER_ERROR: '카카오에서 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.',
  MISSING_REQUIRED_ATTRIBUTE: '닉네임 제공에 동의해야 로그인할 수 있습니다.',
  PROVIDER_DISABLED: '지금은 카카오 로그인을 사용할 수 없습니다.',
  UNKNOWN: '로그인하지 못했습니다. 다시 시도해 주세요.',
});

/** 홈에서 로그아웃 요청이 실패했을 때 문구(결정 20261218-auth-logout-relogin-fake, 초안). */
export const LOGOUT_FAILED_MESSAGE = '로그아웃하지 못했습니다. 다시 시도해 주세요.';

/** 오류 코드의 문구. 모르는 코드면 UNKNOWN 문구, 코드가 없으면(null·빈 값) null. */
export function messageFor(code) {
  if (!code) {
    return null;
  }
  return Object.hasOwn(ERROR_MESSAGES, code) ? ERROR_MESSAGES[code] : ERROR_MESSAGES.UNKNOWN;
}
