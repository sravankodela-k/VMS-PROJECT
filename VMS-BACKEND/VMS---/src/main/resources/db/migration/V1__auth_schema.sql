-- Module 1 (Authentication and Access): tables 1-7 of the VMS table inventory.

CREATE TABLE roles (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(50)  NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    description  VARCHAR(255) NULL,
    system_role  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    created_by   BIGINT       NULL,
    updated_by   BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE permissions (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    module      VARCHAR(50)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  BIGINT       NULL,
    updated_by  BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_permissions_code UNIQUE (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE role_permissions (
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE users (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    email                 VARCHAR(190) NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    full_name             VARCHAR(150) NOT NULL,
    phone                 VARCHAR(20)  NULL,
    role_id               BIGINT       NOT NULL,
    status                VARCHAR(20)  NOT NULL,
    must_change_password  BOOLEAN      NOT NULL DEFAULT FALSE,
    failed_login_attempts INT          NOT NULL DEFAULT 0,
    locked_until          DATETIME(6)  NULL,
    last_login_at         DATETIME(6)  NULL,
    password_changed_at   DATETIME(6)  NULL,
    created_at            DATETIME(6)  NOT NULL,
    updated_at            DATETIME(6)  NOT NULL,
    created_by            BIGINT       NULL,
    updated_by            BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id),
    INDEX idx_users_role (role_id),
    INDEX idx_users_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE user_sessions (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    session_id       VARCHAR(64)  NOT NULL,
    user_id          BIGINT       NOT NULL,
    ip_address       VARCHAR(45)  NULL,
    user_agent       VARCHAR(512) NULL,
    device_label     VARCHAR(120) NULL,
    created_at       DATETIME(6)  NOT NULL,
    last_activity_at DATETIME(6)  NOT NULL,
    expires_at       DATETIME(6)  NOT NULL,
    revoked_at       DATETIME(6)  NULL,
    revoke_reason    VARCHAR(60)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_sessions_session_id UNIQUE (session_id),
    CONSTRAINT fk_user_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_user_sessions_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Holds password-reset tokens and login OTP codes (only SHA-256 hashes are stored).
CREATE TABLE password_reset_tokens (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    user_id      BIGINT      NOT NULL,
    token_hash   CHAR(64)    NOT NULL,
    purpose      VARCHAR(20) NOT NULL,
    challenge_id VARCHAR(64) NULL,
    attempts     INT         NOT NULL DEFAULT 0,
    expires_at   DATETIME(6) NOT NULL,
    used_at      DATETIME(6) NULL,
    created_at   DATETIME(6) NOT NULL,
    request_ip   VARCHAR(45) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_prt_token_hash UNIQUE (token_hash),
    CONSTRAINT uk_prt_challenge UNIQUE (challenge_id),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_prt_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE login_history (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NULL,
    email_attempted VARCHAR(255) NOT NULL,
    event_type      VARCHAR(40)  NOT NULL,
    success         BOOLEAN      NOT NULL,
    ip_address      VARCHAR(45)  NULL,
    user_agent      VARCHAR(512) NULL,
    details         VARCHAR(255) NULL,
    created_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_login_history_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_login_history_user (user_id),
    INDEX idx_login_history_created (created_at),
    INDEX idx_login_history_event (event_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
