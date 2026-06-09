-- V017: Module Notification
CREATE TABLE notifications
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16)   NOT NULL,
    title      VARCHAR(200) NOT NULL,
    body       TEXT         NOT NULL,
    category   VARCHAR(50),
    ref_type   VARCHAR(50),
    ref_id     BINARY(16),
    is_read    BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at    DATETIME,
    created_at DATETIME              DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notifications_user (user_id),
    INDEX idx_notifications_read (user_id, is_read)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE notification_preferences
(
    id            BINARY(16) PRIMARY KEY,
    user_id       BINARY(16)  NOT NULL,
    category      VARCHAR(50) NOT NULL,
    push_enabled  BOOLEAN     NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN     NOT NULL DEFAULT TRUE,
    INDEX idx_notif_prefs_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE notification_dnd_schedules
(
    id         BINARY(16) PRIMARY KEY,
    user_id    BINARY(16) NOT NULL,
    start_time TIME,
    end_time   TIME,
    enabled    BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE KEY uk_dnd_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
