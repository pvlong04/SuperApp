-- V018: Module Search
CREATE TABLE search_history
(
    id          BINARY(16) PRIMARY KEY,
    user_id     BINARY(16)   NOT NULL,
    keyword     VARCHAR(300) NOT NULL,
    searched_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_search_history_user (user_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;

CREATE TABLE trending_keywords
(
    id            BINARY(16) PRIMARY KEY,
    keyword       VARCHAR(300) NOT NULL,
    search_count  INT DEFAULT 0,
    trending_date DATE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
