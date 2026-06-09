-- ============================================================
-- V016: Module Chat — conversations, participants, messages, attachments, blocks
-- ============================================================

CREATE TABLE conversations
(
    id         BINARY(16) PRIMARY KEY,
    type       VARCHAR(15) NOT NULL DEFAULT 'DIRECT',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME    NULL ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_by VARCHAR(100)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE conversation_participants
(
    id                   BINARY(16) PRIMARY KEY,
    conversation_id      BINARY(16) NOT NULL,
    user_id              BINARY(16) NOT NULL,
    last_read_message_id BINARY(16),
    joined_at            DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_conv_user (conversation_id, user_id),
    INDEX idx_conv_participants_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE messages
(
    id              BINARY(16) PRIMARY KEY,
    conversation_id BINARY(16)  NOT NULL,
    sender_id       BINARY(16)  NOT NULL,
    content         TEXT,
    type            VARCHAR(10) NOT NULL DEFAULT 'TEXT',
    recalled        BOOLEAN     NOT NULL DEFAULT FALSE,
    recalled_at     DATETIME,
    created_at      DATETIME             DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_messages_conversation (conversation_id),
    INDEX idx_messages_sender (sender_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE message_attachments
(
    id         BINARY(16) PRIMARY KEY,
    message_id BINARY(16)   NOT NULL,
    file_url   VARCHAR(500) NOT NULL,
    file_name  VARCHAR(200),
    file_size  BIGINT,
    mime_type  VARCHAR(100),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_msg_attachments_message (message_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE chat_blocks
(
    blocker_id BINARY(16) NOT NULL,
    blocked_id BINARY(16) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (blocker_id, blocked_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
