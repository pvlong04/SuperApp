-- ============================================================
-- V013: Module Wallet — wallets, transactions, limits, qr_tokens
-- ============================================================

CREATE TABLE wallets (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id               BIGINT NOT NULL,
    balance               DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    currency              VARCHAR(3) DEFAULT 'VND',
    totp_secret_encrypted VARCHAR(512),
    totp_enabled          BOOLEAN NOT NULL DEFAULT FALSE,
    kyc_tier              VARCHAR(10) DEFAULT 'BASIC',
    created_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    UNIQUE KEY uk_wallets_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wallet_transactions (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id              BIGINT NOT NULL,
    type                   VARCHAR(15) NOT NULL,
    amount                 DECIMAL(15,2) NOT NULL,
    balance_after          DECIMAL(15,2),
    ref_type               VARCHAR(50),
    ref_id                 BIGINT,
    counterparty_wallet_id BIGINT,
    description            VARCHAR(500),
    idempotency_key        VARCHAR(36),
    created_at             DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wallet_tx_idempotency (idempotency_key),
    INDEX idx_wallet_tx_wallet (wallet_id),
    INDEX idx_wallet_tx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wallet_limits (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    kyc_tier             VARCHAR(10) NOT NULL,
    daily_topup_limit    DECIMAL(15,2),
    daily_withdraw_limit DECIMAL(15,2),
    daily_transfer_limit DECIMAL(15,2),
    single_tx_limit      DECIMAL(15,2),
    require_2fa_above    DECIMAL(15,2),
    UNIQUE KEY uk_wallet_limits_tier (kyc_tier)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed default limits
INSERT INTO wallet_limits (kyc_tier, daily_topup_limit, daily_withdraw_limit, daily_transfer_limit, single_tx_limit, require_2fa_above) VALUES
    ('BASIC',    2000000,  1000000,  1000000,  500000,   200000),
    ('STANDARD', 10000000, 5000000,  5000000,  2000000,  1000000),
    ('PREMIUM',  50000000, 20000000, 20000000, 10000000, 5000000);

CREATE TABLE wallet_qr_tokens (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id  BIGINT NOT NULL,
    token      VARCHAR(100) NOT NULL,
    amount     DECIMAL(15,2),
    expires_at DATETIME NOT NULL,
    used       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_qr_token (token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
