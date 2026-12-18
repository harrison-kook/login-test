// 로그인 화면 /login (결정 20261218-auth-screens-errors, 20261218-auth-a11y-and-review-nits).
// 본문 바로가기, 제목(h1), 카카오 로그인 버튼(KAKAO_LOGIN_URL 로 이동), errorCode 가 있으면 오류 문구(role=alert).
import { useRef } from 'react';
import { KAKAO_LOGIN_URL } from '../api/auth.js';
import { messageFor } from '../auth/errorMessages.js';
import SkipLink from '../components/SkipLink.jsx';
import { navigate } from '../navigation.js';

/** @param {{ errorCode?: string | null }} props */
export default function LoginPage({ errorCode }) {
  const mainRef = useRef(null);
  const message = messageFor(errorCode);
  return (
    <>
      <SkipLink targetRef={mainRef} />
      <main id="main" ref={mainRef} tabIndex={-1}>
        <h1>로그인</h1>
        {message && <p role="alert">{message}</p>}
        <button type="button" onClick={() => navigate(KAKAO_LOGIN_URL)}>
          카카오 로그인
        </button>
      </main>
    </>
  );
}
