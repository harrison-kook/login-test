-- 목적: AU1 간편로그인 회원(member)과 소셜 계정 연결(social_account) 테이블을 만든다.
-- 근거: 결정 20261218-auth-db, 20261218-auth-scope-member (기준 문서 없음: 미결 20261218-docs-spec-missing)
-- 대상 DB: PostgreSQL
-- 선행 스크립트: 없음
-- 되돌리기: 20261218-01-ddl-auth-member.rollback.sql
-- 다시 실행해도 안전하다(IF NOT EXISTS).
-- 문자열 길이는 명세에 없어 제한하지 않는다(text). 길이 제한이 정해지면 새 스크립트로 바꾼다.
-- 공급자 토큰은 저장하지 않는다(결정 20261218-auth-db).
-- 실행: (실행한 사람이 날짜·환경을 적는다)

CREATE TABLE IF NOT EXISTS member (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nickname        text        NOT NULL,
    email           text        NULL,
    created_at      timestamptz NOT NULL,
    last_login_at   timestamptz NOT NULL
);

COMMENT ON TABLE  member               IS '회원(간편로그인 첫 로그인 때 자동 가입)';
COMMENT ON COLUMN member.nickname      IS '닉네임(필수, 공급자 제공)';
COMMENT ON COLUMN member.email         IS '이메일(선택, 공급자 제공. 같은 이메일이어도 자동 연결하지 않는다)';
COMMENT ON COLUMN member.created_at    IS '가입 일시';
COMMENT ON COLUMN member.last_login_at IS '최근 로그인 일시';

CREATE TABLE IF NOT EXISTS social_account (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id         bigint      NOT NULL REFERENCES member (id),
    provider          text        NOT NULL CHECK (provider IN ('kakao', 'naver')),
    provider_user_id  text        NOT NULL,
    linked_at         timestamptz NOT NULL,
    CONSTRAINT uk_social_account_provider_user UNIQUE (provider, provider_user_id)
);

CREATE INDEX IF NOT EXISTS ix_social_account_member_id ON social_account (member_id);

COMMENT ON TABLE  social_account                  IS '회원과 공급자 계정 연결';
COMMENT ON COLUMN social_account.provider         IS '공급자(kakao, naver)';
COMMENT ON COLUMN social_account.provider_user_id IS '공급자 사용자 ID';
COMMENT ON COLUMN social_account.linked_at        IS '연결 일시';
