// 본문 바로가기(결정 20261218-auth-a11y-and-review-nits 1).
// 경로(pathname) 라우팅이라 해시 앵커로 이동하지 않고, 누르면 본문(main)에 포커스를 준다.
/** @param {{ targetRef: { current: HTMLElement | null } }} props */
export default function SkipLink({ targetRef }) {
  function handleClick(event) {
    event.preventDefault();
    targetRef.current?.focus();
  }
  return (
    <a href="#main" className="skip-link" onClick={handleClick}>
      본문 바로가기
    </a>
  );
}
