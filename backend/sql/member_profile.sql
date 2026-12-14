-- 신규/기존 개발 DB 모두: login.sql 실행 후 한 번만 실행합니다.
-- 기존 회원의 이름은 NULL이며 최초 저장 시 설정됩니다.
USE dur_service;
ALTER TABLE app_member ADD COLUMN display_name VARCHAR(30) NULL;
