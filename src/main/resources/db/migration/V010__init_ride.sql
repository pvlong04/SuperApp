-- ============================================================
-- V010: Module Ride — rides, ride_stops, ride_locations, ride_ratings, parcels
-- ============================================================

CREATE TABLE rides
(
    id               BINARY(16) PRIMARY KEY,
    user_id          BINARY(16) NOT NULL,
    driver_id        BINARY(16),
    vehicle_type     VARCHAR(10) NOT NULL,
    status           VARCHAR(15) NOT NULL,
    pickup_address   VARCHAR(500),
    pickup_lat       DECIMAL(10, 7),
    pickup_lng       DECIMAL(10, 7),
    dropoff_address  VARCHAR(500),
    dropoff_lat      DECIMAL(10, 7),
    dropoff_lng      DECIMAL(10, 7),
    distance_km      DECIMAL(6, 2),
    estimated_fare   DECIMAL(15, 2),
    actual_fare      DECIMAL(15, 2),
    surge_multiplier DECIMAL(3, 1) DEFAULT 1.0,
    cancel_reason    VARCHAR(500),
    started_at       DATETIME,
    completed_at     DATETIME,
    idempotency_key  VARCHAR(36),
    created_at       DATETIME      DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_rides_idempotency (idempotency_key),
    INDEX idx_rides_user (user_id),
    INDEX idx_rides_driver (driver_id),
    INDEX idx_rides_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE ride_stops
(
    id         BINARY(16) PRIMARY KEY,
    ride_id    BINARY(16) NOT NULL,
    stop_order INT    NOT NULL,
    address    VARCHAR(500),
    latitude   DECIMAL(10, 7),
    longitude  DECIMAL(10, 7),
    arrived_at DATETIME,
    INDEX idx_ride_stops_ride (ride_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Partitioned by RANGE on recorded_at (monthly)
CREATE TABLE ride_locations
(
    id          BINARY(16),
    ride_id     BINARY(16)     NOT NULL,
    latitude    DECIMAL(10, 7) NOT NULL,
    longitude   DECIMAL(10, 7) NOT NULL,
    recorded_at DATETIME       NOT NULL,
    PRIMARY KEY (id, recorded_at),
    INDEX idx_ride_loc_ride (ride_id),
    INDEX idx_ride_loc_time (recorded_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
    PARTITION BY RANGE (YEAR(recorded_at) * 100 + MONTH(recorded_at)) (
        PARTITION p202601 VALUES LESS THAN (202602),
        PARTITION p202602 VALUES LESS THAN (202603),
        PARTITION p202603 VALUES LESS THAN (202604),
        PARTITION p202604 VALUES LESS THAN (202605),
        PARTITION p202605 VALUES LESS THAN (202606),
        PARTITION p202606 VALUES LESS THAN (202607),
        PARTITION p202607 VALUES LESS THAN (202608),
        PARTITION p202608 VALUES LESS THAN (202609),
        PARTITION p202609 VALUES LESS THAN (202610),
        PARTITION p202610 VALUES LESS THAN (202611),
        PARTITION p202611 VALUES LESS THAN (202612),
        PARTITION p202612 VALUES LESS THAN (202701),
        PARTITION p_future VALUES LESS THAN MAXVALUE
        );

CREATE TABLE ride_ratings
(
    id         BINARY(16) PRIMARY KEY,
    ride_id    BINARY(16) NOT NULL,
    user_id    BINARY(16) NOT NULL,
    driver_id  BINARY(16) NOT NULL,
    rating     INT    NOT NULL,
    comment    TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_ride_ratings_ride (ride_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE parcels
(
    id              BINARY(16) PRIMARY KEY,
    user_id         BINARY(16) NOT NULL,
    driver_id       BINARY(16),
    status          VARCHAR(15) NOT NULL,
    pickup_address  VARCHAR(500),
    pickup_lat      DECIMAL(10, 7),
    pickup_lng      DECIMAL(10, 7),
    dropoff_address VARCHAR(500),
    dropoff_lat     DECIMAL(10, 7),
    dropoff_lng     DECIMAL(10, 7),
    receiver_name   VARCHAR(100),
    receiver_phone  VARCHAR(20),
    description     VARCHAR(500),
    weight_kg       DECIMAL(5, 2),
    estimated_fee   DECIMAL(15, 2),
    actual_fee      DECIMAL(15, 2),
    idempotency_key VARCHAR(36),
    created_at      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME    NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    UNIQUE KEY uk_parcels_idempotency (idempotency_key),
    INDEX idx_parcels_user (user_id),
    INDEX idx_parcels_driver (driver_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
