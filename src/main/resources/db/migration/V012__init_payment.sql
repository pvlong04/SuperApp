-- ============================================================
-- V012: Module Payment — payments, transactions, methods, bank_accounts, refunds, webhooks, retries
-- ============================================================

CREATE TABLE payments
(
    id             BINARY(16) PRIMARY KEY,
    order_id       BINARY(16),
    ref_type       VARCHAR(15) COMMENT 'ORDER, RIDE, FOOD_ORDER, WALLET_TOPUP',
    ref_id         BINARY(16),
    user_id        BINARY(16)     NOT NULL,
    amount         DECIMAL(15, 2) NOT NULL,
    payment_method VARCHAR(10),
    status         VARCHAR(10)    NOT NULL,
    gateway_tx_id  VARCHAR(100),
    payment_url    VARCHAR(1000),
    paid_at        DATETIME,
    created_at     DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_payments_user (user_id),
    INDEX idx_payments_ref (ref_type, ref_id),
    INDEX idx_payments_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE transactions
(
    id                    BINARY(16) PRIMARY KEY,
    payment_id            BINARY(16)  NOT NULL,
    type                  VARCHAR(10) NOT NULL,
    amount                DECIMAL(15, 2),
    status                VARCHAR(10) NOT NULL,
    gateway_response_json JSON,
    created_at            DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_transactions_payment (payment_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE payment_methods
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16) NOT NULL,
    type       VARCHAR(10),
    token      VARCHAR(500),
    last_four  VARCHAR(4),
    brand      VARCHAR(20),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME         DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_payment_methods_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE bank_accounts
(
    id             BINARY(16) PRIMARY KEY,
    user_id        BINARY(16) NOT NULL,
    bank_name      VARCHAR(100),
    account_number VARCHAR(50),
    account_holder VARCHAR(100),
    verified       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at     DATETIME         DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_bank_accounts_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE refunds
(
    id          BINARY(16) PRIMARY KEY,
    payment_id  BINARY(16)  NOT NULL,
    user_id     BINARY(16)  NOT NULL,
    amount      DECIMAL(15, 2),
    reason      VARCHAR(500),
    status      VARCHAR(10) NOT NULL,
    reviewed_by BINARY(16),
    reviewed_at DATETIME,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_refunds_payment (payment_id),
    INDEX idx_refunds_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE webhook_events
(
    id           BINARY(16) PRIMARY KEY,
    provider     VARCHAR(20)  NOT NULL,
    external_id  VARCHAR(100) NOT NULL,
    event_type   VARCHAR(50),
    payload_json JSON,
    processed    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   DATETIME              DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_webhook_provider_ext (provider, external_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE payment_retries
(
    id            BINARY(16) PRIMARY KEY,
    payment_id    BINARY(16)  NOT NULL,
    listener_type VARCHAR(50),
    payload_json  JSON,
    status        VARCHAR(15) NOT NULL,
    retry_count   INT      DEFAULT 0,
    next_retry_at DATETIME,
    last_error    TEXT,
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_retries_payment (payment_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
