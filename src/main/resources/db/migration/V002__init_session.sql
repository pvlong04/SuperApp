-- ============================================================
-- V002: Module Session — refresh_tokens, user_sessions, otp, login_attempts
-- ============================================================

CREATE TABLE refresh_tokens
(
    id          BINARY(16) PRIMARY KEY,
    user_id     BINARY(16)   NOT NULL,
    token_hash  VARCHAR(255) NOT NULL,
    device_info VARCHAR(255),
    ip_address  VARCHAR(45),
    expires_at  DATETIME     NOT NULL,
    revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  DATETIME              DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_refresh_token_hash (token_hash),
    INDEX idx_refresh_tokens_user (user_id),
    INDEX idx_refresh_tokens_expires (expires_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE user_sessions
(
    id               BINARY(16) PRIMARY KEY,
    user_id          BINARY(16) NOT NULL,
    refresh_token_id BINARY(16),
    device_name      VARCHAR(100),
    device_type      VARCHAR(50),
    ip_address       VARCHAR(45),
    last_seen_at     DATETIME,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_sessions_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE otp_records
(
    id         BINARY(16) PRIMARY KEY,
    phone      VARCHAR(20)  NOT NULL,
    code_hash  VARCHAR(255) NOT NULL,
    purpose    VARCHAR(20),
    attempts   INT          NOT NULL DEFAULT 0,
    verified   BOOLEAN      NOT NULL DEFAULT FALSE,
    expires_at DATETIME     NOT NULL,
    created_at DATETIME              DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_otp_phone_purpose (phone, purpose)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE login_attempts
(
    id             BINARY(16) PRIMARY KEY,
    identifier     VARCHAR(255) NOT NULL,
    ip_address     VARCHAR(45),
    success        BOOLEAN,
    failure_reason VARCHAR(100),
    attempted_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_login_attempts_identifier_time (identifier, attempted_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
