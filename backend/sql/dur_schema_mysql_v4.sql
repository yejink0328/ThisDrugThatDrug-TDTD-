-- =====================================================
-- 이약저약(TDTD) DB 통합 스키마  (MySQL 8.0.16+)
--
-- 이 파일 하나로 dur_service DB의 모든 테이블을 만든다.
--   약·규칙(6): drug, ingredient, ingredient_alias, drug_ingredient,
--               ingredient_efficacy_group, contraindication
--   회원·저장(5): member_withdrawal, app_member, saved_combination, saved_combination_medicine,
--               remember_login
--
-- * 샘플(TEST) 데이터는 없다. 약·규칙 데이터는 시드 파일(sql/seed/dur_seed.sql)이나
--   scripts/load-data.sh 로 넣는다.
-- * 여러 번 실행해도 안전하다 (CREATE ... IF NOT EXISTS). 이미 있는 테이블은 건드리지 않는다.
-- * CHECK 제약은 8.0.16 이상에서만 실제로 동작한다.
-- * 설계 배경과 적재 규칙의 자세한 설명은 dur_schema_mysql_v3.sql 의 주석을 참고한다.
--
-- 사용 (한글이 깨지지 않도록 문자셋을 지정한다):
--   mysql -u root -p --default-character-set=utf8mb4 < backend/sql/schema.sql
-- =====================================================

CREATE DATABASE IF NOT EXISTS dur_service
  DEFAULT CHARACTER SET utf8mb4;
USE dur_service;

-- -----------------------------------------------------
-- 앱 접속 계정 (필요할 때만 주석을 풀고, 비밀번호를 직접 정해서 실행한다)
-- 이 계정은 데이터 읽기·쓰기만 가능하고 테이블을 만들거나 지울 수 없다.
-- -----------------------------------------------------
-- CREATE USER IF NOT EXISTS 'tdtd_app'@'localhost' IDENTIFIED BY '여기에_비밀번호';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON dur_service.* TO 'tdtd_app'@'localhost';

-- =====================================================
-- 1. 약·규칙 테이블
-- =====================================================

-- 검색에 나오는 약 = 적재가 끝난 약 (한 트랜잭션으로 묶고 마지막에 커밋)
CREATE TABLE IF NOT EXISTS drug (
  item_seq   VARCHAR(20)  NOT NULL COMMENT '품목기준코드 (ITEM_SEQ)',
  item_name  VARCHAR(200) NOT NULL COMMENT '품목명 (ITEM_NAME)',
  synced_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '적재 완료 시각',
  PRIMARY KEY (item_seq),
  KEY idx_drug_name (item_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분 마스터: DUR 성분코드가 성분의 동일성 기준
CREATE TABLE IF NOT EXISTS ingredient (
  ingredient_code  VARCHAR(20)  NOT NULL COMMENT 'DUR 성분코드 (INGR_CODE, 예: D000762)',
  name_kor         VARCHAR(200) NOT NULL COMMENT '대표 성분명',
  PRIMARY KEY (ingredient_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분명 표기 사전: 같은 성분의 다른 표기(염 종류, 제형 등)를 하나의 코드로 모음
-- source: DUR = API에서 수집, MANUAL = 사람이 확인해 추가
CREATE TABLE IF NOT EXISTS ingredient_alias (
  alias_name       VARCHAR(200) NOT NULL COMMENT '성분명 표기',
  ingredient_code  VARCHAR(20)  NOT NULL,
  material_code    VARCHAR(20)  NULL     COMMENT '원료 M코드 (예: M040353), 추적용',
  source           VARCHAR(10)  NOT NULL DEFAULT 'DUR',
  PRIMARY KEY (alias_name),
  KEY idx_alias_code (ingredient_code),
  KEY idx_alias_material (material_code),
  CONSTRAINT fk_alias_ing FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_alias_source CHECK (source IN ('DUR', 'MANUAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 약의 성분 (이름은 품목조회 MATERIAL_NAME 기준, 약 안에서 중복 제거)
-- match_type: DICT     = 성분명을 사전(ingredient_alias)에서 찾아 코드를 얻음
--             UNMAPPED = 코드를 찾지 못함 (ingredient_code NULL, 사람이 검토할 대상)
CREATE TABLE IF NOT EXISTS drug_ingredient (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  item_seq         VARCHAR(20)  NOT NULL,
  ingredient_name  VARCHAR(200) NOT NULL,
  ingredient_code  VARCHAR(20)  NULL,
  match_type       VARCHAR(10)  NOT NULL DEFAULT 'UNMAPPED',
  PRIMARY KEY (id),
  UNIQUE KEY uq_di (item_seq, ingredient_name),
  KEY idx_di_code (ingredient_code),
  KEY idx_di_name (ingredient_name),
  CONSTRAINT fk_di_drug FOREIGN KEY (item_seq) REFERENCES drug (item_seq),
  CONSTRAINT fk_di_ing  FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_di_match CHECK (match_type IN ('DICT', 'UNMAPPED')),
  CONSTRAINT chk_di_code  CHECK ((match_type = 'UNMAPPED') = (ingredient_code IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분별 효능군 (성분정보 효능군중복 API: EFFECT_CODE 필드에 효능군 이름이 들어 있음)
CREATE TABLE IF NOT EXISTS ingredient_efficacy_group (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  ingredient_code  VARCHAR(20)  NOT NULL,
  group_name       VARCHAR(100) NOT NULL COMMENT '효능군명 (EFFECT_CODE 필드의 값)',
  series_name      VARCHAR(100) NULL     COMMENT '세부 계열 (SERS_NAME, 화면 문구용)',
  PRIMARY KEY (id),
  UNIQUE KEY uq_ieg (ingredient_code, group_name),
  KEY idx_ieg_group (group_name),
  CONSTRAINT fk_ieg_ing FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 병용금기: 성분 쌍 한 줄. 규칙이 한 방향으로만 들어 있으므로 (a <= b)로 정렬해 합친다.
CREATE TABLE IF NOT EXISTS contraindication (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  ingredient_a  VARCHAR(20) NOT NULL COMMENT '항상 ingredient_b 이하인 코드',
  ingredient_b  VARCHAR(20) NOT NULL,
  reason        TEXT        NULL     COMMENT 'PROHBT_CONTENT (금기 사유)',
  notice_date   DATE        NULL     COMMENT 'NOTIFICATION_DATE',
  PRIMARY KEY (id),
  UNIQUE KEY uq_contra (ingredient_a, ingredient_b),
  CONSTRAINT fk_contra_a FOREIGN KEY (ingredient_a) REFERENCES ingredient (ingredient_code),
  CONSTRAINT fk_contra_b FOREIGN KEY (ingredient_b) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_contra_order CHECK (ingredient_a <= ingredient_b)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- =====================================================
-- 2. 회원·저장 테이블
-- =====================================================

-- 회원 (카카오 로그인은 kakao_id만 채워지고 login_id, password_hash는 NULL)
-- display_name: 회원 이름. 최초 저장 시 설정되며 그 전에는 NULL.
CREATE TABLE IF NOT EXISTS app_member (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  login_id       VARCHAR(50)  NULL,
  password_hash  VARCHAR(255) NULL,
  kakao_id       BIGINT       NULL,
  created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  display_name   VARCHAR(30)  NULL,

  PRIMARY KEY (id),
  UNIQUE KEY uk_member_login_id (login_id),
  UNIQUE KEY uk_member_kakao_id (kakao_id),

  CONSTRAINT ck_member_credentials CHECK (
    (
      login_id IS NOT NULL
      AND CHAR_LENGTH(TRIM(login_id)) > 0
      AND password_hash IS NOT NULL
      AND CHAR_LENGTH(password_hash) > 0
    )
    OR
    (
      login_id IS NULL
      AND password_hash IS NULL
      AND kakao_id IS NOT NULL
    )
  )
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- 약 조합 저장: member_id로 조합이 누구 것인지 구분, 같은 회원 안에서 이름 중복 불가
CREATE TABLE IF NOT EXISTS saved_combination (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  member_id  BIGINT       NOT NULL,
  name       VARCHAR(100) NOT NULL,
  saved_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (id),
  UNIQUE KEY uk_combination_member_name (member_id, name),

  CONSTRAINT ck_combination_name
    CHECK (CHAR_LENGTH(TRIM(name)) > 0),

  CONSTRAINT fk_combination_member
    FOREIGN KEY (member_id)
    REFERENCES app_member (id)
    ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- 조합에 포함된 약 (저장 당시의 이름과 성분을 그대로 보관, sort_order로 순서 유지)
CREATE TABLE IF NOT EXISTS saved_combination_medicine (
  combination_id  BIGINT NOT NULL,

  drug_id VARCHAR(100)
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_bin
    NOT NULL,

  name        VARCHAR(255) NOT NULL,
  ingredient  TEXT         NOT NULL,
  sort_order  INT          NOT NULL,

  PRIMARY KEY (combination_id, drug_id),
  UNIQUE KEY uk_medicine_order (combination_id, sort_order),

  CONSTRAINT ck_medicine_order
    CHECK (sort_order >= 0),

  CONSTRAINT fk_medicine_combination
    FOREIGN KEY (combination_id)
    REFERENCES saved_combination (id)
    ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

-- 로그인 유지(remember-me): 토큰 원문이 아니라 해시만 저장한다
CREATE TABLE IF NOT EXISTS remember_login (
  token_hash  CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  member_id   BIGINT    NOT NULL,
  expires_at  TIMESTAMP NOT NULL,
  PRIMARY KEY (token_hash),
  INDEX ix_remember_login_member (member_id),
  CONSTRAINT fk_remember_login_member FOREIGN KEY (member_id)
    REFERENCES app_member (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS member_withdrawal (
  member_id BIGINT NOT NULL PRIMARY KEY,
  unlinked BOOLEAN NOT NULL DEFAULT FALSE,
  retry_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_withdrawal_retry (retry_at),
  CONSTRAINT fk_withdrawal_member FOREIGN KEY (member_id)
    REFERENCES app_member (id) ON DELETE CASCADE
) ENGINE=InnoDB;
