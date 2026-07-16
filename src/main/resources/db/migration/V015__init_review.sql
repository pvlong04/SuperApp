-- ============================================================
-- V015: Module Review — reviews, images, replies, reports, helpful
-- ============================================================

CREATE TABLE reviews
(
    id            BINARY(16) PRIMARY KEY,
    user_id       BINARY(16)  NOT NULL,
    order_id      BINARY(16)  NOT NULL,
    product_id    BINARY(16)  NOT NULL,
    shop_id       BINARY(16)  NOT NULL,
    rating        INT         NOT NULL,
    content       TEXT,
    status        VARCHAR(10) NOT NULL DEFAULT 'VISIBLE',
    helpful_count INT                  DEFAULT 0,
    created_at    DATETIME             DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reviews_product (product_id),
    INDEX idx_reviews_shop (shop_id),
    INDEX idx_reviews_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE review_images
(
    id         BINARY(16) PRIMARY KEY,
    review_id  BINARY(16)   NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    sort_order INT DEFAULT 0,
    INDEX idx_review_images_review (review_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE review_replies
(
    id         BINARY(16) PRIMARY KEY,
    review_id  BINARY(16) NOT NULL,
    user_id    BINARY(16) NOT NULL,
    content    TEXT   NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_review_replies_review (review_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE review_reports
(
    id          BINARY(16) PRIMARY KEY,
    review_id   BINARY(16)  NOT NULL,
    user_id     BINARY(16)  NOT NULL,
    reason      VARCHAR(10),
    description VARCHAR(500),
    status      VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    created_at  DATETIME             DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_review_reports_review (review_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE review_helpful
(
    user_id    BINARY(16) NOT NULL,
    review_id  BINARY(16) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, review_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- =========================
-- Triggers for Review module
-- 1) Auto-generate UUID for reviews (if application omits id)
-- 2) Maintain reviews.helpful_count when review_helpful rows are inserted/deleted
-- =========================

DROP TRIGGER IF EXISTS trg_reviews_before_insert_uuid;
DELIMITER $$
CREATE TRIGGER trg_reviews_before_insert_uuid
BEFORE INSERT ON reviews
FOR EACH ROW
BEGIN
  IF NEW.id IS NULL OR NEW.id = '' THEN
    SET NEW.id = UNHEX(REPLACE(UUID(), '-', ''));
  END IF;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_review_helpful_after_insert;
DELIMITER $$
CREATE TRIGGER trg_review_helpful_after_insert
AFTER INSERT ON review_helpful
FOR EACH ROW
BEGIN
  UPDATE reviews SET helpful_count = COALESCE(helpful_count,0) + 1 WHERE id = NEW.review_id;
END$$
DELIMITER ;

DROP TRIGGER IF EXISTS trg_review_helpful_after_delete;
DELIMITER $$
CREATE TRIGGER trg_review_helpful_after_delete
AFTER DELETE ON review_helpful
FOR EACH ROW
BEGIN
  UPDATE reviews SET helpful_count = GREATEST(COALESCE(helpful_count,0) - 1, 0) WHERE id = OLD.review_id;
END$$
DELIMITER ;

