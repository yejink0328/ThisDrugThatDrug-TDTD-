-- 회원테이블 --



CREATE TABLE IF NOT EXISTS app_member (
    id BIGINT NOT NULL AUTO_INCREMENT, 
    -- 회원번호 자동증가 --
    login_id VARCHAR(50) NULL,
    password_hash VARCHAR(255) NULL,
    kakao_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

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

  -- 약조합 저장 테이블 --


  CREATE TABLE IF NOT EXISTS saved_combination (
    id BIGINT NOT NULL AUTO_INCREMENT,
    member_id BIGINT NOT NULL, 
    -- member_id로 조합이 누구것인지 구분 --
    name VARCHAR(100) NOT NULL,
    saved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    UNIQUE KEY uk_combination_member_name (member_id, name),
    -- 중복 이름 저장되지 않도록 unique --

    CONSTRAINT ck_combination_name
        CHECK (CHAR_LENGTH(TRIM(name)) > 0),

    CONSTRAINT fk_combination_member
        FOREIGN KEY (member_id)
        REFERENCES app_member (id)
        ON DELETE CASCADE

) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;

  -- 조합 내 약 테이블 --

  CREATE TABLE IF NOT EXISTS saved_combination_medicine (
    combination_id BIGINT NOT NULL,

    drug_id VARCHAR(100)
        CHARACTER SET utf8mb4
        COLLATE utf8mb4_bin
        NOT NULL,

    name VARCHAR(255) NOT NULL,
    ingredient TEXT NOT NULL,
    sort_order INT NOT NULL,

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