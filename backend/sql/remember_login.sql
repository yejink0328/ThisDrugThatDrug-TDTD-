USE dur_service;

CREATE TABLE IF NOT EXISTS remember_login (
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    member_id BIGINT NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    PRIMARY KEY (token_hash),
    INDEX ix_remember_login_member (member_id),
    CONSTRAINT fk_remember_login_member FOREIGN KEY (member_id)
        REFERENCES app_member (id) ON DELETE CASCADE
) ENGINE=InnoDB;

