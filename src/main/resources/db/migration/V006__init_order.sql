-- ============================================================
-- V006: Module Order — orders, order_items, history, shipments, invoices, tips
-- ============================================================

CREATE TABLE orders
(
    id                        BINARY(16) PRIMARY KEY,
    user_id                   BINARY(16)     NOT NULL,
    shop_id                   BINARY(16)     NOT NULL,
    order_number              VARCHAR(30)    NOT NULL,
    status                    VARCHAR(15)    NOT NULL DEFAULT 'PENDING',
    subtotal                  DECIMAL(15, 2) NOT NULL,
    shipping_fee              DECIMAL(15, 2)          DEFAULT 0.00,
    discount_amount           DECIMAL(15, 2)          DEFAULT 0.00,
    total_amount              DECIMAL(15, 2) NOT NULL,
    voucher_code              VARCHAR(50),
    payment_method            VARCHAR(10),
    shipping_address_snapshot JSON           NOT NULL,
    cancel_reason             VARCHAR(500),
    cancelled_at              DATETIME,
    idempotency_key           VARCHAR(36),
    created_at                DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                DATETIME       NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by                VARCHAR(100),
    updated_by                VARCHAR(100),
    UNIQUE KEY uk_orders_number (order_number),
    UNIQUE KEY uk_orders_idempotency (idempotency_key),
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_shop (shop_id),
    INDEX idx_orders_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_items
(
    id                    BINARY(16) PRIMARY KEY,
    order_id              BINARY(16)     NOT NULL,
    sku_id                BINARY(16)     NOT NULL,
    product_name_snapshot VARCHAR(300)   NOT NULL,
    sku_name_snapshot     VARCHAR(200),
    price_snapshot        DECIMAL(15, 2) NOT NULL,
    quantity              INT            NOT NULL,
    image_url_snapshot    VARCHAR(500),
    INDEX idx_order_items_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_history
(
    id          BINARY(16) PRIMARY KEY,
    order_id    BINARY(16)  NOT NULL,
    from_status VARCHAR(20),
    to_status   VARCHAR(20) NOT NULL,
    note        VARCHAR(500),
    actor_id    BINARY(16),
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_history_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE shipments
(
    id                 BINARY(16) PRIMARY KEY,
    order_id           BINARY(16) NOT NULL,
    tracking_number    VARCHAR(50),
    carrier            VARCHAR(100),
    status             VARCHAR(15),
    estimated_delivery DATETIME,
    shipped_at         DATETIME,
    delivered_at       DATETIME,
    created_at         DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_shipments_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE invoices
(
    id             BINARY(16) PRIMARY KEY,
    order_id       BINARY(16)  NOT NULL,
    invoice_number VARCHAR(30) NOT NULL,
    file_url       VARCHAR(500),
    generated_at   DATETIME,
    UNIQUE KEY uk_invoices_order (order_id),
    UNIQUE KEY uk_invoices_number (invoice_number)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_tips
(
    id         BINARY(16) PRIMARY KEY,
    order_id   BINARY(16)     NOT NULL,
    user_id    BINARY(16)     NOT NULL,
    amount     DECIMAL(15, 2) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_order_tips_order (order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4

-- =========================
-- Triggers for Orders module
-- 1) Manage SKU stock when order_items are inserted or deleted
-- 2) Recalculate orders.total_amount when order_items change
-- WARNING: For high-concurrency environments, prefer application-level locking (SELECT ... FOR UPDATE)
-- =========================

-- Decrease SKU stock before inserting an order item
DROP TRIGGER IF EXISTS trg_order_items_before_insert;
DELIMITER $$
CREATE TRIGGER trg_order_items_before_insert
BEFORE INSERT ON order_items
FOR EACH ROW
BEGIN
  DECLARE curstock INT;
  SELECT stock INTO curstock FROM skus WHERE id = NEW.sku_id LIMIT 1;
  IF curstock IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'SKU not found for order_items insert';
  END IF;
  IF curstock < NEW.quantity THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Insufficient stock for SKU';
  END IF;
  UPDATE skus SET stock = stock - NEW.quantity WHERE id = NEW.sku_id;
END$$
DELIMITER ;

-- Restore SKU stock after an order item is deleted (e.g., order cancelled)
DROP TRIGGER IF EXISTS trg_order_items_after_delete;
DELIMITER $$
CREATE TRIGGER trg_order_items_after_delete
AFTER DELETE ON order_items
FOR EACH ROW
BEGIN
  UPDATE skus SET stock = stock + OLD.quantity WHERE id = OLD.sku_id;
END$$
DELIMITER ;

-- Recalculate order total after insert/update/delete of order_items
DROP TRIGGER IF EXISTS trg_order_items_after_change;
DELIMITER $$
CREATE TRIGGER trg_order_items_after_change
AFTER INSERT ON order_items
FOR EACH ROW
BEGIN
  UPDATE orders SET total_amount = (
    SELECT COALESCE(SUM(price_snapshot * quantity),0) FROM order_items WHERE order_id = NEW.order_id
  ) WHERE id = NEW.order_id;
END$$
DELIMITER ;

-- For UPDATE and DELETE cases we create separate triggers reusing OLD/NEW appropriately
DROP TRIGGER IF EXISTS trg_order_items_after_update;
DELIMITER $$
CREATE TRIGGER trg_order_items_after_update
AFTER UPDATE ON order_items
FOR EACH ROW
BEGIN
  UPDATE orders SET total_amount = (
    SELECT COALESCE(SUM(price_snapshot * quantity),0) FROM order_items WHERE order_id = NEW.order_id
  ) WHERE id = NEW.order_id;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_order_items_after_delete_total;
DELIMITER $$
CREATE TRIGGER trg_order_items_after_delete_total
AFTER DELETE ON order_items
FOR EACH ROW
BEGIN
  UPDATE orders SET total_amount = (
    SELECT COALESCE(SUM(price_snapshot * quantity),0) FROM order_items WHERE order_id = OLD.order_id
  ) WHERE id = OLD.order_id;
END$$
DELIMITER ;
  COLLATE = utf8mb4_unicode_ci;
