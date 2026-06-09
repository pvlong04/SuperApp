-- ============================================================
-- V009: Module Driver — drivers, vehicles, jobs, earnings, incentives, location_history
-- ============================================================

CREATE TABLE drivers
(
    id              BINARY(16) PRIMARY KEY,
    user_id         BINARY(16) NOT NULL,
    license_number  VARCHAR(50),
    is_online       BOOLEAN     NOT NULL DEFAULT FALSE,
    acceptance_rate DECIMAL(5, 2)        DEFAULT 100.00,
    rating_avg      DECIMAL(2, 1)        DEFAULT 5.0,
    total_trips     INT                  DEFAULT 0,
    status          VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    created_at      DATETIME             DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_drivers_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE vehicles
(
    id           BINARY(16) PRIMARY KEY,
    driver_id    BINARY(16) NOT NULL,
    type         VARCHAR(10) NOT NULL,
    plate_number VARCHAR(20),
    brand        VARCHAR(50),
    model        VARCHAR(50),
    color        VARCHAR(30),
    is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   DATETIME             DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_vehicles_plate (plate_number),
    INDEX idx_vehicles_driver (driver_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE driver_jobs
(
    id               BINARY(16) PRIMARY KEY,
    type             VARCHAR(10) NOT NULL COMMENT 'RIDE, FOOD, PARCEL',
    ref_id           BINARY(16)  NOT NULL COMMENT 'Polymorphic FK — no DB constraint',
    driver_id        BINARY(16),
    status           VARCHAR(15) NOT NULL,
    pickup_lat       DECIMAL(10, 7),
    pickup_lng       DECIMAL(10, 7),
    dropoff_lat      DECIMAL(10, 7),
    dropoff_lng      DECIMAL(10, 7),
    offer_expires_at DATETIME,
    accepted_at      DATETIME,
    completed_at     DATETIME,
    created_at       DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_driver_jobs_driver (driver_id),
    INDEX idx_driver_jobs_type_ref (type, ref_id),
    INDEX idx_driver_jobs_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE driver_earnings
(
    id               BINARY(16) PRIMARY KEY,
    driver_id        BINARY(16)     NOT NULL,
    job_id           BINARY(16)     NOT NULL,
    amount           DECIMAL(15, 2) NOT NULL,
    tip_amount       DECIMAL(15, 2) DEFAULT 0.00,
    incentive_amount DECIMAL(15, 2) DEFAULT 0.00,
    earning_date     DATE           NOT NULL,
    created_at       DATETIME       DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_earnings_driver (driver_id),
    INDEX idx_earnings_date (earning_date)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE driver_incentives
(
    id            BINARY(16) PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    type          VARCHAR(15),
    target_value  DECIMAL(15, 2),
    reward_amount DECIMAL(15, 2),
    start_date    DATE,
    end_date      DATE,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE driver_incentive_progress
(
    id            BINARY(16) PRIMARY KEY,
    driver_id     BINARY(16) NOT NULL,
    incentive_id  BINARY(16) NOT NULL,
    current_value DECIMAL(15, 2)   DEFAULT 0.00,
    completed     BOOLEAN NOT NULL DEFAULT FALSE,
    completed_at  DATETIME,
    UNIQUE KEY uk_driver_incentive (driver_id, incentive_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

-- Partitioned by RANGE on recorded_at (monthly)
CREATE TABLE driver_location_history
(
    id          BINARY(16),
    driver_id   BINARY(16)     NOT NULL,
    latitude    DECIMAL(10, 7) NOT NULL,
    longitude   DECIMAL(10, 7) NOT NULL,
    speed       DECIMAL(5, 1),
    heading     DECIMAL(5, 1),
    recorded_at DATETIME       NOT NULL,
    PRIMARY KEY (id, recorded_at),
    INDEX idx_driver_loc_driver (driver_id),
    INDEX idx_driver_loc_time (recorded_at)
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
