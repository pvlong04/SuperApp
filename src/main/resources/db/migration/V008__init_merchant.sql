-- ============================================================
-- V008: Module Merchant — merchants, payouts, shipping_methods, bulk_import_jobs
-- ============================================================

CREATE TABLE merchants
(
    id            BINARY(16) PRIMARY KEY,
    user_id       BINARY(16) NOT NULL,
    shop_id       BINARY(16),
    business_name VARCHAR(200),
    tax_id        VARCHAR(50),
    bank_name     VARCHAR(100),
    bank_account  VARCHAR(50),
    status        VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    created_at    DATETIME             DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_merchants_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE merchant_payouts
(
    id             BINARY(16) PRIMARY KEY,
    merchant_id    BINARY(16)     NOT NULL,
    amount         DECIMAL(15, 2) NOT NULL,
    status         VARCHAR(15)    NOT NULL,
    bank_reference VARCHAR(100),
    requested_at   DATETIME,
    completed_at   DATETIME,
    INDEX idx_payouts_merchant (merchant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE shipping_methods
(
    id             BINARY(16) PRIMARY KEY,
    shop_id        BINARY(16)   NOT NULL,
    name           VARCHAR(100) NOT NULL,
    base_fee       DECIMAL(15, 2),
    free_threshold DECIMAL(15, 2),
    estimated_days INT,
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
    INDEX idx_shipping_shop (shop_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE bulk_import_jobs
(
    id                BINARY(16) PRIMARY KEY,
    merchant_id       BINARY(16)   NOT NULL,
    file_url          VARCHAR(500) NOT NULL,
    status            VARCHAR(15)  NOT NULL,
    total_rows        INT,
    success_count     INT      DEFAULT 0,
    error_count       INT      DEFAULT 0,
    error_detail_json JSON,
    created_at        DATETIME DEFAULT CURRENT_TIMESTAMP,
    completed_at      DATETIME,
    INDEX idx_import_merchant (merchant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
