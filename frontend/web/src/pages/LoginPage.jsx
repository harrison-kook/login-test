// 로그인 화면 /login (결정 20261218-auth-screens-errors).
// 카카오 로그인 버튼(KAKAO_LOGIN_URL 로 이동), errorCode 가 있으면 오류 문구.
import { KAKAO_LOGIN_URL } from '../api/auth.js';
import { messageFor } from '../auth/errorMessages.js';
import { navigate } from '../navigation.js';

/** @param {{ errorCode?: string | null }} props */
export default function LoginPage({ errorCode }) {
  const message = messageFor(errorCode);
  return (
    <main>
      {message && <p>{message}</p>}
      <button type="button" onClick={() => navigate(KAKAO_LOGIN_URL)}>
        카카오 로그인
      </button>
    </main>
  );
}
