-- 경고: 테이블과 데이터를 지운다. 되돌릴 때만, 백업 뒤 실행한다.
-- 되돌리는 스크립트: 20261218-01-ddl-auth-member.sql
-- 대상 DB: PostgreSQL
-- 실행: (실행한 사람이 날짜·환경을 적는다)

DROP TABLE IF EXISTS social_account;
DROP TABLE IF EXISTS member;
