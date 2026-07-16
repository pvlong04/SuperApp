-- ============================================================
-- V005: Module Cart — carts, cart_items, saved_cart_items
-- ============================================================

CREATE TABLE carts
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16) NOT NULL,
    updated_at DATETIME,
    UNIQUE KEY uk_carts_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE cart_items
(
    id       BINARY(16) PRIMARY KEY,
    cart_id  BINARY(16) NOT NULL,
    sku_id   BINARY(16) NOT NULL,
    quantity INT    NOT NULL,
    added_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_cart_sku (cart_id, sku_id),
    INDEX idx_cart_items_cart (cart_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE saved_cart_items
(
    id       BINARY(16) PRIMARY KEY,
    user_id  BINARY(16) NOT NULL,
    sku_id   BINARY(16) NOT NULL,
    saved_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_saved_user_sku (user_id, sku_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
