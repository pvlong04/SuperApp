-- ============================================================
-- V007: Module Returns — disputes, dispute_messages, returns, return_items
-- ============================================================

CREATE TABLE order_disputes
(
    id              BINARY(16) PRIMARY KEY,
    order_id        BINARY(16)   NOT NULL,
    user_id         BINARY(16)   NOT NULL,
    reason          VARCHAR(500) NOT NULL,
    status          VARCHAR(15)  NOT NULL DEFAULT 'OPEN',
    resolution_note TEXT,
    resolved_by     BINARY(16),
    resolved_at     DATETIME,
    created_at      DATETIME              DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_disputes_order (order_id),
    INDEX idx_disputes_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_dispute_messages
(
    id         BINARY(16) PRIMARY KEY,
    dispute_id BINARY(16) NOT NULL,
    sender_id  BINARY(16) NOT NULL,
    content    TEXT   NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_dispute_msgs_dispute (dispute_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_returns
(
    id            BINARY(16) PRIMARY KEY,
    order_id      BINARY(16)   NOT NULL,
    user_id       BINARY(16)   NOT NULL,
    reason        VARCHAR(500) NOT NULL,
    status        VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    refund_amount DECIMAL(15, 2),
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    INDEX idx_returns_order (order_id),
    INDEX idx_returns_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_return_items
(
    id            BINARY(16) PRIMARY KEY,
    return_id     BINARY(16) NOT NULL,
    order_item_id BINARY(16) NOT NULL,
    quantity      INT    NOT NULL,
    INDEX idx_return_items_return (return_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
