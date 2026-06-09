-- ============================================================
-- V004: Module Catalog — categories, shops, products, skus, images, attributes, favorites, Q&A
-- ============================================================

CREATE TABLE categories
(
    id         BINARY(16) PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    slug       VARCHAR(100),
    parent_id  BINARY(16),
    icon_url   VARCHAR(500),
    sort_order INT                   DEFAULT 0,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at DATETIME              DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_categories_slug (slug),
    INDEX idx_categories_parent (parent_id),
    CONSTRAINT fk_categories_parent FOREIGN KEY (parent_id) REFERENCES categories (id) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE shops
(
    id             BINARY(16) PRIMARY KEY,
    owner_id       BINARY(16)   NOT NULL,
    name           VARCHAR(200) NOT NULL,
    slug           VARCHAR(200),
    description    TEXT,
    logo_url       VARCHAR(500),
    cover_url      VARCHAR(500),
    is_verified    BOOLEAN      NOT NULL DEFAULT FALSE,
    rating_avg     DECIMAL(2, 1)         DEFAULT 0.0,
    follower_count INT                   DEFAULT 0,
    status         VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by     VARCHAR(100),
    updated_by     VARCHAR(100),
    UNIQUE KEY uk_shops_slug (slug),
    INDEX idx_shops_owner (owner_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE shop_followers
(
    user_id    BINARY(16) NOT NULL,
    shop_id    BINARY(16) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, shop_id),
    INDEX idx_shop_followers_shop (shop_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE products
(
    id           BINARY(16) PRIMARY KEY,
    shop_id      BINARY(16)   NOT NULL,
    category_id  BINARY(16),
    name         VARCHAR(300) NOT NULL,
    slug         VARCHAR(300),
    description  TEXT,
    min_price    DECIMAL(15, 2),
    max_price    DECIMAL(15, 2),
    rating_avg   DECIMAL(2, 1)         DEFAULT 0.0,
    review_count INT                   DEFAULT 0,
    sold_count   INT                   DEFAULT 0,
    status       VARCHAR(10)  NOT NULL DEFAULT 'DRAFT',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by   VARCHAR(100),
    updated_by   VARCHAR(100),
    UNIQUE KEY uk_products_slug (slug),
    INDEX idx_products_shop (shop_id),
    INDEX idx_products_category (category_id),
    INDEX idx_products_status (status),
    FULLTEXT INDEX ft_products_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE skus
(
    id              BINARY(16) PRIMARY KEY,
    product_id      BINARY(16)     NOT NULL,
    sku_code        VARCHAR(50),
    name            VARCHAR(200),
    price           DECIMAL(15, 2) NOT NULL,
    stock           INT            NOT NULL DEFAULT 0,
    version         INT            NOT NULL DEFAULT 0,
    attributes_json JSON,
    is_active       BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME       NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    UNIQUE KEY uk_skus_code (sku_code),
    INDEX idx_skus_product (product_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_images
(
    id         BINARY(16) PRIMARY KEY,
    product_id BINARY(16)   NOT NULL,
    image_url  VARCHAR(500) NOT NULL,
    sort_order INT      DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_product_images_product (product_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_attributes
(
    id         BINARY(16) PRIMARY KEY,
    product_id BINARY(16)   NOT NULL,
    attr_name  VARCHAR(100) NOT NULL,
    attr_value VARCHAR(500) NOT NULL,
    INDEX idx_product_attrs_product (product_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_favorites
(
    user_id    BINARY(16) NOT NULL,
    product_id BINARY(16) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, product_id),
    INDEX idx_product_favorites_product (product_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_questions
(
    id          BINARY(16) PRIMARY KEY,
    product_id  BINARY(16) NOT NULL,
    user_id     BINARY(16) NOT NULL,
    question    TEXT   NOT NULL,
    answer      TEXT,
    answered_by BINARY(16),
    answered_at DATETIME,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_product_questions_product (product_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
