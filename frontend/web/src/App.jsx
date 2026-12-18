// 경로별 화면: /login → LoginPage(쿼리 error 를 errorCode 로), 그 밖 → HomePage.
import HomePage from './pages/HomePage.jsx';
import LoginPage from './pages/LoginPage.jsx';

export default function App() {
  const { pathname, search } = window.location;
  if (pathname === '/login') {
    return <LoginPage errorCode={new URLSearchParams(search).get('error')} />;
  }
  return <HomePage />;
}
