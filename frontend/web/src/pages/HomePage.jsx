// 홈 / (결정 20261218-auth-screens-errors, 20261218-auth-a11y-and-review-nits: 본문 바로가기·h1·role=alert).
// 로그인 회원 닉네임과 로그아웃 버튼. 미로그인이면 /login 으로 보낸다. 로그아웃하면 /login 으로 보낸다.
// 로그아웃이 실패하면 홈에 머물고 LOGOUT_FAILED_MESSAGE 를 보여 준다(결정 20261218-auth-logout-relogin-fake).
// 회원 정보를 받기 전과 /api/me 가 401 이 아닌 오류일 때의 화면은 미결(20261218-auth-screen-states)이라 아무것도 보이지 않는다.
import { useEffect, useRef, useState } from 'react';
import { fetchMe, logout } from '../api/auth.js';
import { LOGOUT_FAILED_MESSAGE } from '../auth/errorMessages.js';
import SkipLink from '../components/SkipLink.jsx';
import { navigate } from '../navigation.js';

export default function HomePage() {
  const mainRef = useRef(null);
  const [me, setMe] = useState(null);
  const [logoutFailed, setLogoutFailed] = useState(false);

  useEffect(() => {
    let active = true;
    fetchMe()
      .then((result) => {
        if (!active) return;
        if (result === null) {
          navigate('/login');
        } else {
          setMe(result);
        }
      })
      .catch(() => {
        // 미결 20261218-auth-screen-states 3: 401 이 아닌 오류의 화면은 정하지 않았다.
      });
    return () => {
      active = false;
    };
  }, []);

  async function handleLogout() {
    try {
      await logout();
    } catch {
      setLogoutFailed(true);
      return;
    }
    navigate('/login');
  }

  return (
    <>
      <SkipLink targetRef={mainRef} />
      <main id="main" ref={mainRef} tabIndex={-1}>
        <h1>홈</h1>
        {me && (
          <>
            <p>{me.nickname}</p>
            {logoutFailed && <p role="alert">{LOGOUT_FAILED_MESSAGE}</p>}
            <button type="button" onClick={handleLogout}>
              로그아웃
            </button>
          </>
        )}
      </main>
    </>
  );
}
