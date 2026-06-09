-- ============================================================
-- V001: Module Identity — users, roles, permissions, 2FA, OAuth
-- ============================================================

CREATE TABLE users
(
    id             BINARY(16) PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    status         VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
    email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    phone_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_phone (phone),
    INDEX idx_users_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE roles
(
    id          BINARY(16) PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    UNIQUE KEY uk_roles_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Seed default roles
INSERT INTO roles (name, description)
VALUES ('USER', 'Default user role'),
       ('MERCHANT', 'Merchant/Seller role'),
       ('DRIVER', 'Driver role'),
       ('ADMIN', 'Administrator role');

CREATE TABLE permissions
(
    id          BINARY(16) PRIMARY KEY,
    code        VARCHAR(100) NOT NULL,
    resource    VARCHAR(50),
    action      VARCHAR(50),
    description VARCHAR(255),
    UNIQUE KEY uk_permissions_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE role_permissions
(
    role_id       BINARY(16) NOT NULL,
    permission_id BINARY(16) NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE user_roles
(
    user_id     BINARY(16) NOT NULL,
    role_id     BINARY(16) NOT NULL,
    assigned_at DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE user_2fa
(
    id                    BINARY(16) PRIMARY KEY,
    user_id               BINARY(16)   NOT NULL,
    totp_secret_encrypted VARCHAR(512) NOT NULL,
    enabled               BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            DATETIME              DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_2fa_user (user_id),
    CONSTRAINT fk_2fa_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE oauth_accounts
(
    id               BINARY(16) PRIMARY KEY,
    user_id          BINARY(16)   NOT NULL,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    access_token     TEXT,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_oauth_provider_user (provider, provider_user_id),
    CONSTRAINT fk_oauth_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- =========================
-- Triggers for Identity module
-- These triggers help automatically generate binary UUIDs for PKs when INSERT omits id
-- and keep `updated_at` in sync for `users`.
-- Note: triggers are small and deterministic. For heavy logic consider application-level handling.
-- =========================

DROP TRIGGER IF EXISTS trg_roles_before_insert_uuid;
DELIMITER $$
CREATE TRIGGER trg_roles_before_insert_uuid
BEFORE INSERT ON roles
FOR EACH ROW
BEGIN
  -- If id is not provided in INSERT, generate 16-byte binary UUID to avoid PK errors
  IF NEW.id IS NULL OR NEW.id = '' THEN
    SET NEW.id = UNHEX(REPLACE(UUID(), '-', ''));
  END IF;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_permissions_before_insert_uuid;
DELIMITER $$
CREATE TRIGGER trg_permissions_before_insert_uuid
BEFORE INSERT ON permissions
FOR EACH ROW
BEGIN
  IF NEW.id IS NULL OR NEW.id = '' THEN
    SET NEW.id = UNHEX(REPLACE(UUID(), '-', ''));
  END IF;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_users_before_insert_uuid;
DELIMITER $$
CREATE TRIGGER trg_users_before_insert_uuid
BEFORE INSERT ON users
FOR EACH ROW
BEGIN
  IF NEW.id IS NULL OR NEW.id = '' THEN
    SET NEW.id = UNHEX(REPLACE(UUID(), '-', ''));
  END IF;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_users_before_update_timestamp;
DELIMITER $$
CREATE TRIGGER trg_users_before_update_timestamp
BEFORE UPDATE ON users
FOR EACH ROW
BEGIN
  -- Ensure updated_at is set to current timestamp on every UPDATE
  SET NEW.updated_at = CURRENT_TIMESTAMP;
END$$
DELIMITER ;

