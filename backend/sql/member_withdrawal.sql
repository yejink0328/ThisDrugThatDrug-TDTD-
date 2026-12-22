CREATE TABLE IF NOT EXISTS member_withdrawal (
  member_id BIGINT NOT NULL PRIMARY KEY,
  unlinked BOOLEAN NOT NULL DEFAULT FALSE,
  retry_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX ix_withdrawal_retry (retry_at),
  CONSTRAINT fk_withdrawal_member FOREIGN KEY (member_id)
    REFERENCES app_member (id) ON DELETE CASCADE
) ENGINE=InnoDB;
