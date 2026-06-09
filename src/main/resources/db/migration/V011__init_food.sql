-- ============================================================
-- V011: Module Food — cuisines, restaurants, menus, items, options, food_orders, group orders, promotions
-- ============================================================

CREATE TABLE cuisines
(
    id       BINARY(16) PRIMARY KEY,
    name     VARCHAR(100) NOT NULL,
    icon_url VARCHAR(500),
    UNIQUE KEY uk_cuisines_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE restaurants
(
    id               BINARY(16) PRIMARY KEY,
    owner_id         BINARY(16)   NOT NULL,
    name             VARCHAR(200) NOT NULL,
    description      TEXT,
    address          VARCHAR(500),
    latitude         DECIMAL(10, 7),
    longitude        DECIMAL(10, 7),
    phone            VARCHAR(20),
    logo_url         VARCHAR(500),
    cover_url        VARCHAR(500),
    rating_avg       DECIMAL(2, 1)         DEFAULT 0.0,
    is_open          BOOLEAN      NOT NULL DEFAULT TRUE,
    open_time        TIME,
    close_time       TIME,
    min_order_amount DECIMAL(15, 2)        DEFAULT 0.00,
    delivery_fee     DECIMAL(15, 2)        DEFAULT 0.00,
    status           VARCHAR(10),
    created_at       DATETIME              DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_restaurants_owner (owner_id),
    FULLTEXT INDEX ft_restaurants_name (name)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE restaurant_favorites
(
    user_id       BINARY(16) NOT NULL,
    restaurant_id BINARY(16) NOT NULL,
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, restaurant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE menus
(
    id            BINARY(16) PRIMARY KEY,
    restaurant_id BINARY(16)   NOT NULL,
    name          VARCHAR(100) NOT NULL,
    sort_order    INT                   DEFAULT 0,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    INDEX idx_menus_restaurant (restaurant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE menu_items
(
    id           BINARY(16) PRIMARY KEY,
    menu_id      BINARY(16)     NOT NULL,
    name         VARCHAR(200)   NOT NULL,
    description  TEXT,
    price        DECIMAL(15, 2) NOT NULL,
    image_url    VARCHAR(500),
    is_available BOOLEAN        NOT NULL DEFAULT TRUE,
    sort_order   INT                     DEFAULT 0,
    INDEX idx_menu_items_menu (menu_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE menu_options
(
    id           BINARY(16) PRIMARY KEY,
    menu_item_id BINARY(16)   NOT NULL,
    name         VARCHAR(100) NOT NULL,
    required     BOOLEAN      NOT NULL DEFAULT FALSE,
    max_select   INT                   DEFAULT 1,
    INDEX idx_menu_options_item (menu_item_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE menu_option_values
(
    id          BINARY(16) PRIMARY KEY,
    option_id   BINARY(16)   NOT NULL,
    value       VARCHAR(100) NOT NULL,
    extra_price DECIMAL(15, 2) DEFAULT 0.00,
    INDEX idx_option_values_option (option_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE food_orders
(
    id               BINARY(16) PRIMARY KEY,
    user_id          BINARY(16) NOT NULL,
    restaurant_id    BINARY(16) NOT NULL,
    driver_id        BINARY(16),
    status           VARCHAR(15) NOT NULL,
    subtotal         DECIMAL(15, 2),
    delivery_fee     DECIMAL(15, 2),
    discount_amount  DECIMAL(15, 2)       DEFAULT 0.00,
    total_amount     DECIMAL(15, 2),
    delivery_address VARCHAR(500),
    delivery_lat     DECIMAL(10, 7),
    delivery_lng     DECIMAL(10, 7),
    note             TEXT,
    cancel_reason    VARCHAR(500),
    idempotency_key  VARCHAR(36),
    created_at       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME    NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    UNIQUE KEY uk_food_orders_idempotency (idempotency_key),
    INDEX idx_food_orders_user (user_id),
    INDEX idx_food_orders_restaurant (restaurant_id),
    INDEX idx_food_orders_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE food_order_items
(
    id                 BINARY(16) PRIMARY KEY,
    food_order_id      BINARY(16) NOT NULL,
    menu_item_id       BINARY(16) NOT NULL,
    item_name_snapshot VARCHAR(200),
    price_snapshot     DECIMAL(15, 2),
    quantity           INT    NOT NULL,
    INDEX idx_food_order_items_order (food_order_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE food_order_item_options
(
    id                 BINARY(16) PRIMARY KEY,
    food_order_item_id BINARY(16) NOT NULL,
    option_name        VARCHAR(100),
    value_name         VARCHAR(100),
    extra_price        DECIMAL(15, 2)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE group_food_orders
(
    id            BINARY(16) PRIMARY KEY,
    host_user_id  BINARY(16)  NOT NULL,
    restaurant_id BINARY(16)  NOT NULL,
    join_code     VARCHAR(10) NOT NULL,
    status        VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    food_order_id BINARY(16),
    expires_at    DATETIME,
    created_at    DATETIME             DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_join_code (join_code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE group_food_order_participants
(
    id             BINARY(16) PRIMARY KEY,
    group_order_id BINARY(16) NOT NULL,
    user_id        BINARY(16) NOT NULL,
    items_json     JSON,
    joined_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_participant (group_order_id, user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE food_promotions
(
    id             BINARY(16) PRIMARY KEY,
    restaurant_id  BINARY(16) NOT NULL,
    title          VARCHAR(200),
    discount_type  VARCHAR(10),
    discount_value DECIMAL(15, 2),
    min_order      DECIMAL(15, 2),
    start_at       DATETIME,
    end_at         DATETIME,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    INDEX idx_food_promos_restaurant (restaurant_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
