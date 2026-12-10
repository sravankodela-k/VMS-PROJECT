-- Shared services (module M13) first needed by Module 2: audit trail (status history) and in-app notifications.

CREATE TABLE audit_logs (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    entity_type        VARCHAR(40)  NOT NULL,
    entity_id          BIGINT       NOT NULL,
    action             VARCHAR(40)  NOT NULL,
    old_value          VARCHAR(100) NULL,
    new_value          VARCHAR(100) NULL,
    reason             VARCHAR(500) NULL,
    performed_by       BIGINT       NULL,
    performed_by_email VARCHAR(190) NULL,
    created_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    type       VARCHAR(40)  NOT NULL,
    title      VARCHAR(150) NOT NULL,
    message    VARCHAR(500) NOT NULL,
    link       VARCHAR(255) NULL,
    read_at    DATETIME(6)  NULL,
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, read_at),
    INDEX idx_notifications_user_created (user_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
