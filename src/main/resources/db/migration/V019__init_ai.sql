-- V019: Module AI — ai_sessions, ai_messages, ai_feedback, faq_documents, fraud_alerts, fraud_feature_logs

CREATE TABLE ai_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, topic VARCHAR(200),
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE', created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    closed_at DATETIME, INDEX idx_ai_sessions_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, session_id BIGINT NOT NULL, role VARCHAR(10) NOT NULL,
    content TEXT NOT NULL, token_count INT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_ai_messages_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE ai_feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, message_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
    rating VARCHAR(15) NOT NULL, comment TEXT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE faq_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(300) NOT NULL, content TEXT NOT NULL,
    qdrant_point_id VARCHAR(100), status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fraud_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
    ref_type VARCHAR(50), ref_id BIGINT, risk_score DOUBLE NOT NULL,
    decision VARCHAR(10) NOT NULL, reason TEXT,
    reviewed BOOLEAN NOT NULL DEFAULT FALSE, reviewed_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_fraud_alerts_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE fraud_feature_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY, fraud_alert_id BIGINT NOT NULL,
    features_json JSON NOT NULL, model_version VARCHAR(50),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
