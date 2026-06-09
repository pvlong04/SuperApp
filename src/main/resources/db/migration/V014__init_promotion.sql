-- ============================================================
-- V014: Module Promotion — vouchers, user_vouchers, promotions, flash_sales, loyalty, banners
-- ============================================================

CREATE TABLE vouchers
(
    id                BINARY(16) PRIMARY KEY,
    code              VARCHAR(50) NOT NULL,
    discount_type     VARCHAR(10),
    discount_value    DECIMAL(15, 2),
    max_discount      DECIMAL(15, 2),
    min_order_amount  DECIMAL(15, 2)       DEFAULT 0.00,
    quota             INT,
    used_count        INT                  DEFAULT 0,
    single_use_global BOOLEAN     NOT NULL DEFAULT FALSE,
    start_at          DATETIME,
    end_at            DATETIME,
    is_active         BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at        DATETIME             DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_vouchers_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE user_vouchers
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16) NOT NULL,
    voucher_id BINARY(16) NOT NULL,
    claimed_at DATETIME,
    used       BOOLEAN NOT NULL DEFAULT FALSE,
    used_at    DATETIME,
    UNIQUE KEY uk_user_voucher (user_id, voucher_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE promotions
(
    id          BINARY(16) PRIMARY KEY,
    name        VARCHAR(200),
    type        VARCHAR(15),
    description TEXT,
    start_at    DATETIME,
    end_at      DATETIME,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    created_by  BINARY(16),
    created_at  DATETIME         DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE flash_sales
(
    id           BINARY(16) PRIMARY KEY,
    promotion_id BINARY(16),
    name         VARCHAR(200),
    start_at     DATETIME NOT NULL,
    end_at       DATETIME NOT NULL,
    status       VARCHAR(10)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE flash_sale_items
(
    id            BINARY(16) PRIMARY KEY,
    flash_sale_id BINARY(16)     NOT NULL,
    sku_id        BINARY(16)     NOT NULL,
    flash_price   DECIMAL(15, 2) NOT NULL,
    stock         INT            NOT NULL,
    sold_count    INT DEFAULT 0
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE loyalty_points
(
    id             BINARY(16) PRIMARY KEY,
    user_id        BINARY(16) NOT NULL,
    balance        INT    NOT NULL DEFAULT 0,
    total_earned   INT             DEFAULT 0,
    total_redeemed INT             DEFAULT 0,
    updated_at     DATETIME,
    UNIQUE KEY uk_loyalty_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE loyalty_rewards
(
    id              BINARY(16) PRIMARY KEY,
    name            VARCHAR(200),
    description     TEXT,
    points_required INT     NOT NULL,
    reward_type     VARCHAR(10),
    reward_value    VARCHAR(200),
    stock           INT,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE loyalty_redemptions
(
    id           BINARY(16) PRIMARY KEY,
    user_id      BINARY(16) NOT NULL,
    reward_id    BINARY(16) NOT NULL,
    points_spent INT    NOT NULL,
    redeemed_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE banners
(
    id         BINARY(16) PRIMARY KEY,
    title      VARCHAR(200),
    image_url  VARCHAR(500) NOT NULL,
    link_url   VARCHAR(500),
    placement  VARCHAR(10),
    sort_order INT                   DEFAULT 0,
    start_at   DATETIME,
    end_at     DATETIME,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at DATETIME              DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
