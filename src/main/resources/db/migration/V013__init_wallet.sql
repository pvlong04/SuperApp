-- ============================================================
-- V013: Module Wallet — wallets, transactions, limits, qr_tokens
-- ============================================================

CREATE TABLE wallets
(
    id                    BINARY(16) PRIMARY KEY,
    user_id               BINARY(16)     NOT NULL,
    balance               DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    currency              VARCHAR(3)              DEFAULT 'VND',
    totp_secret_encrypted VARCHAR(512),
    totp_enabled          BOOLEAN        NOT NULL DEFAULT FALSE,
    kyc_tier              VARCHAR(10)             DEFAULT 'BASIC',
    created_at            DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME       NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by            VARCHAR(100),
    updated_by            VARCHAR(100),
    UNIQUE KEY uk_wallets_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE wallet_transactions
(
    id                     BINARY(16) PRIMARY KEY,
    wallet_id              BINARY(16)     NOT NULL,
    type                   VARCHAR(15)    NOT NULL,
    amount                 DECIMAL(15, 2) NOT NULL,
    balance_after          DECIMAL(15, 2),
    ref_type               VARCHAR(50),
    ref_id                 BINARY(16),
    counterparty_wallet_id BINARY(16),
    description            VARCHAR(500),
    idempotency_key        VARCHAR(36),
    created_at             DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wallet_tx_idempotency (idempotency_key),
    INDEX idx_wallet_tx_wallet (wallet_id),
    INDEX idx_wallet_tx_created (created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE wallet_limits
(
    id                   BINARY(16) PRIMARY KEY,
    kyc_tier             VARCHAR(10) NOT NULL,
    daily_topup_limit    DECIMAL(15, 2),
    daily_withdraw_limit DECIMAL(15, 2),
    daily_transfer_limit DECIMAL(15, 2),
    single_tx_limit      DECIMAL(15, 2),
    require_2fa_above    DECIMAL(15, 2),
    UNIQUE KEY uk_wallet_limits_tier (kyc_tier)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Seed default limits
-- Insert wallet limits with generated ids for PRIMARY KEY (BINARY(16))
INSERT INTO wallet_limits (id, kyc_tier, daily_topup_limit, daily_withdraw_limit, daily_transfer_limit, single_tx_limit,
                           require_2fa_above)
VALUES (UNHEX(REPLACE(UUID(), '-', '')), 'BASIC', 2000000, 1000000, 1000000, 500000, 200000),
       (UNHEX(REPLACE(UUID(), '-', '')), 'STANDARD', 10000000, 5000000, 5000000, 2000000, 1000000),
       (UNHEX(REPLACE(UUID(), '-', '')), 'PREMIUM', 50000000, 20000000, 20000000, 10000000, 5000000);

CREATE TABLE wallet_qr_tokens
(
    id         BINARY(16) PRIMARY KEY,
    wallet_id  BINARY(16)   NOT NULL,
    token      VARCHAR(100) NOT NULL,
    amount     DECIMAL(15, 2),
    expires_at DATETIME     NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at DATETIME              DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_qr_token (token)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- =========================
-- Triggers for Wallet module
-- 1) Auto-generate UUID for wallets table if id not provided
-- 2) Ledger trigger: compute balance_after for wallet_transactions and update wallets.balance
-- WARNING: For strict financial correctness under concurrency, prefer SELECT ... FOR UPDATE in
-- application transaction or use stored procedures. This trigger implements a simple update.
-- =========================

DROP TRIGGER IF EXISTS trg_wallets_before_insert_uuid;
DELIMITER $$
CREATE TRIGGER trg_wallets_before_insert_uuid
BEFORE INSERT ON wallets
FOR EACH ROW
BEGIN
  IF NEW.id IS NULL OR NEW.id = '' THEN
    SET NEW.id = UNHEX(REPLACE(UUID(), '-', ''));
  END IF;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_wallet_tx_before_insert;
DELIMITER $$
CREATE TRIGGER trg_wallet_tx_before_insert
BEFORE INSERT ON wallet_transactions
FOR EACH ROW
BEGIN
  DECLARE delta DECIMAL(15,2);
  DECLARE curbal DECIMAL(15,2);

  SET delta = 0;
  IF NEW.type IN ('TOPUP','TRANSFER_IN','REFUND','CREDIT','ADJUSTMENT') THEN
    SET delta = NEW.amount;
  ELSEIF NEW.type IN ('WITHDRAW','TRANSFER_OUT','PAYMENT','CHARGEBACK','FEE') THEN
    SET delta = - NEW.amount;
  ELSE
    SET delta = NEW.amount;
  END IF;

  SELECT IFNULL(balance,0) INTO curbal FROM wallets WHERE id = NEW.wallet_id LIMIT 1;
  IF curbal IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Wallet not found for wallet_transactions insert';
  END IF;

  SET NEW.balance_after = curbal + delta;
  UPDATE wallets SET balance = NEW.balance_after WHERE id = NEW.wallet_id;
END$$
DELIMITER ;

