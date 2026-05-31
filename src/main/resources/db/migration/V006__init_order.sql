-- ============================================================
-- V006: Module Order — orders, order_items, history, shipments, invoices, tips
-- ============================================================

CREATE TABLE orders (
    id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id                   BIGINT NOT NULL,
    shop_id                   BIGINT NOT NULL,
    order_number              VARCHAR(30) NOT NULL,
    status                    VARCHAR(15) NOT NULL DEFAULT 'PENDING',
    subtotal                  DECIMAL(15,2) NOT NULL,
    shipping_fee              DECIMAL(15,2) DEFAULT 0.00,
    discount_amount           DECIMAL(15,2) DEFAULT 0.00,
    total_amount              DECIMAL(15,2) NOT NULL,
    voucher_code              VARCHAR(50),
    payment_method            VARCHAR(10),
    shipping_address_snapshot JSON NOT NULL,
    cancel_reason             VARCHAR(500),
    cancelled_at              DATETIME,
    idempotency_key           VARCHAR(36),
    created_at                DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by                VARCHAR(100),
    updated_by                VARCHAR(100),
    UNIQUE KEY uk_orders_number (order_number),
    UNIQUE KEY uk_orders_idempotency (idempotency_key),
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_shop (shop_id),
    INDEX idx_orders_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id              BIGINT NOT NULL,
    sku_id                BIGINT NOT NULL,
    product_name_snapshot VARCHAR(300) NOT NULL,
    sku_name_snapshot     VARCHAR(200),
    price_snapshot        DECIMAL(15,2) NOT NULL,
    quantity              INT NOT NULL,
    image_url_snapshot    VARCHAR(500),
    INDEX idx_order_items_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_history (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20) NOT NULL,
    note        VARCHAR(500),
    actor_id    BIGINT,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_history_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE shipments (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id           BIGINT NOT NULL,
    tracking_number    VARCHAR(50),
    carrier            VARCHAR(100),
    status             VARCHAR(15),
    estimated_delivery DATETIME,
    shipped_at         DATETIME,
    delivered_at       DATETIME,
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_shipments_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE invoices (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id       BIGINT NOT NULL,
    invoice_number VARCHAR(30) NOT NULL,
    file_url       VARCHAR(500),
    generated_at   DATETIME,
    UNIQUE KEY uk_invoices_order (order_id),
    UNIQUE KEY uk_invoices_number (invoice_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_tips (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT NOT NULL,
    user_id    BIGINT NOT NULL,
    amount     DECIMAL(15,2) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_tips_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
