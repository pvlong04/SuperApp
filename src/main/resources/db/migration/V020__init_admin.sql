-- V020: Module Admin — admin_settings, moderation_items, audit_log_critical, audit_logs

CREATE TABLE admin_settings
(
    id            BINARY(16) PRIMARY KEY,
    setting_key   VARCHAR(100) NOT NULL,
    setting_value TEXT         NOT NULL,
    data_type     VARCHAR(20),
    description   VARCHAR(500),
    updated_by    BINARY(16),
    updated_at    DATETIME,
    UNIQUE KEY uk_admin_settings_key (setting_key)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE moderation_items
(
    id          BINARY(16) PRIMARY KEY,
    item_type   VARCHAR(15) NOT NULL,
    item_id     BINARY(16)  NOT NULL,
    reason      VARCHAR(500),
    status      VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    reviewer_id BINARY(16),
    review_note VARCHAR(500),
    created_at  DATETIME             DEFAULT CURRENT_TIMESTAMP,
    reviewed_at DATETIME,
    INDEX idx_moderation_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE audit_log_critical
(
    id             BINARY(16) PRIMARY KEY,
    actor_id       BINARY(16)   NOT NULL,
    action         VARCHAR(100) NOT NULL,
    resource_type  VARCHAR(50),
    resource_id    BINARY(16),
    old_value_json JSON,
    new_value_json JSON,
    ip_address     VARCHAR(45),
    created_at     DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_critical_actor (actor_id),
    INDEX idx_audit_critical_resource (resource_type, resource_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE audit_logs
(
    id           BINARY(16) PRIMARY KEY,
    user_id      BINARY(16),
    action       VARCHAR(100) NOT NULL,
    entity_type  VARCHAR(50),
    entity_id    BINARY(16),
    details_json JSON,
    ip_address   VARCHAR(45),
    user_agent   VARCHAR(500),
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_logs_user (user_id),
    INDEX idx_audit_logs_created (created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
