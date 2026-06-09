-- ============================================================
-- V003: Module User — profiles, addresses, KYC, privacy, device_tokens
-- ============================================================

CREATE TABLE user_profiles
(
    id            BINARY(16) PRIMARY KEY,
    user_id       BINARY(16) NOT NULL,
    display_name  VARCHAR(100),
    avatar_url    VARCHAR(500),
    date_of_birth DATE,
    gender        VARCHAR(10),
    language      VARCHAR(10) DEFAULT 'vi',
    updated_at    DATETIME,
    UNIQUE KEY uk_profiles_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE addresses
(
    id           BINARY(16) PRIMARY KEY,
    user_id      BINARY(16)   NOT NULL,
    label        VARCHAR(50),
    full_address VARCHAR(500) NOT NULL,
    latitude     DECIMAL(10, 7),
    longitude    DECIMAL(10, 7),
    is_default   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by   VARCHAR(100),
    updated_by   VARCHAR(100),
    INDEX idx_addresses_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE kyc_documents
(
    id              BINARY(16) PRIMARY KEY,
    user_id         BINARY(16)   NOT NULL,
    document_type   VARCHAR(10)  NOT NULL,
    front_image_url VARCHAR(500) NOT NULL,
    back_image_url  VARCHAR(500),
    selfie_url      VARCHAR(500) NOT NULL,
    status          VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    reject_reason   VARCHAR(500),
    reviewed_by     BINARY(16),
    reviewed_at     DATETIME,
    created_at      DATETIME              DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_kyc_user (user_id),
    INDEX idx_kyc_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE privacy_settings
(
    id                 BINARY(16) PRIMARY KEY,
    user_id            BINARY(16) NOT NULL,
    show_profile       BOOLEAN NOT NULL DEFAULT TRUE,
    show_last_seen     BOOLEAN NOT NULL DEFAULT TRUE,
    show_online_status BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at         DATETIME,
    UNIQUE KEY uk_privacy_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE device_tokens
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16)   NOT NULL,
    token      VARCHAR(500) NOT NULL,
    platform   VARCHAR(10),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_device_user_token (user_id, token)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Trigger: keep user_profiles.updated_at current on update
-- This ensures the DB updated_at is set even if application forgets to set it.
DROP TRIGGER IF EXISTS trg_user_profiles_before_update_timestamp;
DELIMITER $$
CREATE TRIGGER trg_user_profiles_before_update_timestamp
BEFORE UPDATE ON user_profiles
FOR EACH ROW
BEGIN
  SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$
DELIMITER ;

