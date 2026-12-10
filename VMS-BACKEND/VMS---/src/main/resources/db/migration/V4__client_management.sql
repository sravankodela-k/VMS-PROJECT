-- Module 2 (Client Management): clients, client_documents, client_contacts, client_billing_config + users link.

CREATE TABLE clients (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    company_name        VARCHAR(200)  NOT NULL,
    registration_number VARCHAR(30)   NULL,
    pan_number          VARCHAR(10)   NULL,
    gst_number          VARCHAR(15)   NULL,
    industry            VARCHAR(100)  NULL,
    website             VARCHAR(255)  NULL,
    description         VARCHAR(1000) NULL,
    address_line1       VARCHAR(200)  NOT NULL,
    address_line2       VARCHAR(200)  NULL,
    city                VARCHAR(100)  NOT NULL,
    state               VARCHAR(100)  NULL,
    postal_code         VARCHAR(20)   NULL,
    country             VARCHAR(100)  NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    status_reason       VARCHAR(500)  NULL,
    status_changed_at   DATETIME(6)   NOT NULL,
    submitted_at        DATETIME(6)   NOT NULL,
    reviewed_at         DATETIME(6)   NULL,
    reviewed_by         BIGINT        NULL,
    resubmission_count  INT           NOT NULL DEFAULT 0,
    created_at          DATETIME(6)   NOT NULL,
    updated_at          DATETIME(6)   NOT NULL,
    created_by          BIGINT        NULL,
    updated_by          BIGINT        NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_clients_gst UNIQUE (gst_number),
    CONSTRAINT uk_clients_registration UNIQUE (registration_number),
    INDEX idx_clients_status (status),
    INDEX idx_clients_company (company_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- One client organization has many users (relationship clients -> users).
ALTER TABLE users
    ADD COLUMN client_id BIGINT NULL,
    ADD COLUMN client_admin BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT fk_users_client FOREIGN KEY (client_id) REFERENCES clients (id),
    ADD INDEX idx_users_client (client_id);

CREATE TABLE client_documents (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    client_id     BIGINT       NOT NULL,
    document_type VARCHAR(40)  NOT NULL,
    file_name     VARCHAR(255) NOT NULL,
    storage_key   VARCHAR(255) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    size_bytes    BIGINT       NOT NULL,
    checksum      CHAR(64)     NOT NULL,
    review_status VARCHAR(20)  NOT NULL,
    review_remark VARCHAR(500) NULL,
    reviewed_at   DATETIME(6)  NULL,
    reviewed_by   BIGINT       NULL,
    uploaded_at   DATETIME(6)  NOT NULL,
    uploaded_by   BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_client_documents_key UNIQUE (storage_key),
    CONSTRAINT fk_client_documents_client FOREIGN KEY (client_id) REFERENCES clients (id) ON DELETE CASCADE,
    INDEX idx_client_documents_client (client_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE client_contacts (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    client_id       BIGINT       NOT NULL,
    contact_type    VARCHAR(20)  NOT NULL,
    name            VARCHAR(150) NOT NULL,
    designation     VARCHAR(100) NULL,
    email           VARCHAR(190) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    primary_contact BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    created_by      BIGINT       NULL,
    updated_by      BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_client_contacts_client FOREIGN KEY (client_id) REFERENCES clients (id) ON DELETE CASCADE,
    INDEX idx_client_contacts_client (client_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE client_billing_config (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    client_id            BIGINT       NOT NULL,
    billing_name         VARCHAR(200) NOT NULL,
    address_line1        VARCHAR(200) NOT NULL,
    address_line2        VARCHAR(200) NULL,
    city                 VARCHAR(100) NOT NULL,
    state                VARCHAR(100) NULL,
    postal_code          VARCHAR(20)  NULL,
    country              VARCHAR(100) NOT NULL,
    billing_email        VARCHAR(190) NOT NULL,
    billing_phone        VARCHAR(20)  NULL,
    gst_number           VARCHAR(15)  NULL,
    payment_terms_days   INT          NOT NULL DEFAULT 30,
    currency             CHAR(3)      NOT NULL DEFAULT 'INR',
    invoice_instructions VARCHAR(500) NULL,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    created_by           BIGINT       NULL,
    updated_by           BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_client_billing_client UNIQUE (client_id),
    CONSTRAINT fk_client_billing_client FOREIGN KEY (client_id) REFERENCES clients (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Permissions. Client users themselves act on their own company without needing any of these.
INSERT INTO permissions (code, description, module, created_at, updated_at) VALUES
 ('CLIENT_VIEW',        'View clients, their documents, contacts, billing and history', 'CLIENT', NOW(6), NOW(6)),
 ('CLIENT_UPDATE',      'Edit client profile, KYC data, documents, contacts and billing', 'CLIENT', NOW(6), NOW(6)),
 ('CLIENT_REVIEW',      'Verify documents and approve or reject client registrations',   'CLIENT', NOW(6), NOW(6)),
 ('CLIENT_STATUS',      'Suspend and reactivate clients',                                'CLIENT', NOW(6), NOW(6)),
 ('CLIENT_USER_MANAGE', 'Manage the user accounts of a client organization',             'CLIENT', NOW(6), NOW(6));

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'SUPER_ADMIN' AND p.module = 'CLIENT';

-- ADMIN: "View permitted"
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'CLIENT_VIEW' WHERE r.name = 'ADMIN';
