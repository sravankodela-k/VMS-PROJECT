-- Module 3 (Vendor Management): vendors, vendor_documents, vendor_bank_details, vendor_agreements, vendor_users.
-- The user-to-vendor link lives in vendor_users, so the users table (module 1) is not altered.

CREATE TABLE vendors (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    agency_name         VARCHAR(200)  NOT NULL,
    registration_number VARCHAR(30)   NULL,
    pan_number          VARCHAR(10)   NULL,
    gst_number          VARCHAR(15)   NULL,
    website             VARCHAR(255)  NULL,
    description         VARCHAR(1000) NULL,
    address_line1       VARCHAR(200)  NOT NULL,
    address_line2       VARCHAR(200)  NULL,
    city                VARCHAR(100)  NOT NULL,
    state               VARCHAR(100)  NULL,
    postal_code         VARCHAR(20)   NULL,
    country             VARCHAR(100)  NOT NULL,
    contact_name        VARCHAR(150)  NOT NULL,
    contact_email       VARCHAR(190)  NOT NULL,
    contact_phone       VARCHAR(20)   NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    status_reason       VARCHAR(500)  NULL,
    status_changed_at   DATETIME(6)   NOT NULL,
    tier                VARCHAR(10)   NULL,
    tier_changed_at     DATETIME(6)   NULL,
    submitted_at        DATETIME(6)   NOT NULL,
    reviewed_at         DATETIME(6)   NULL,
    reviewed_by         BIGINT        NULL,
    resubmission_count  INT           NOT NULL DEFAULT 0,
    created_at          DATETIME(6)   NOT NULL,
    updated_at          DATETIME(6)   NOT NULL,
    created_by          BIGINT        NULL,
    updated_by          BIGINT        NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendors_gst UNIQUE (gst_number),
    CONSTRAINT uk_vendors_registration UNIQUE (registration_number),
    INDEX idx_vendors_status (status),
    INDEX idx_vendors_tier (tier),
    INDEX idx_vendors_agency (agency_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE vendor_documents (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    vendor_id     BIGINT       NOT NULL,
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
    CONSTRAINT uk_vendor_documents_key UNIQUE (storage_key),
    CONSTRAINT fk_vendor_documents_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE CASCADE,
    INDEX idx_vendor_documents_vendor (vendor_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- The account number is stored encrypted (AES-GCM); only the last four digits are kept in clear for display.
CREATE TABLE vendor_bank_details (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    vendor_id                BIGINT       NOT NULL,
    account_holder_name      VARCHAR(200) NOT NULL,
    bank_name                VARCHAR(150) NOT NULL,
    branch_name              VARCHAR(150) NULL,
    account_number_encrypted VARCHAR(255) NOT NULL,
    account_last4            CHAR(4)      NOT NULL,
    ifsc_code                VARCHAR(11)  NOT NULL,
    account_type             VARCHAR(10)  NOT NULL,
    created_at               DATETIME(6)  NOT NULL,
    updated_at               DATETIME(6)  NOT NULL,
    created_by               BIGINT       NULL,
    updated_by               BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendor_bank_vendor UNIQUE (vendor_id),
    CONSTRAINT fk_vendor_bank_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE vendor_agreements (
    id                        BIGINT       NOT NULL AUTO_INCREMENT,
    vendor_id                 BIGINT       NOT NULL,
    agreement_number          VARCHAR(50)  NOT NULL,
    title                     VARCHAR(200) NOT NULL,
    effective_date            DATE         NOT NULL,
    expiry_date               DATE         NULL,
    replacement_guarantee_days INT         NOT NULL DEFAULT 90,
    notes                     VARCHAR(500) NULL,
    status                    VARCHAR(20)  NOT NULL,
    termination_reason        VARCHAR(500) NULL,
    terminated_at             DATETIME(6)  NULL,
    created_at                DATETIME(6)  NOT NULL,
    updated_at                DATETIME(6)  NOT NULL,
    created_by                BIGINT       NULL,
    updated_by                BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendor_agreements_number UNIQUE (agreement_number),
    CONSTRAINT fk_vendor_agreements_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE CASCADE,
    INDEX idx_vendor_agreements_vendor (vendor_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Vendor-user mapping: one vendor has many users; a user belongs to at most one vendor.
CREATE TABLE vendor_users (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    vendor_id    BIGINT      NOT NULL,
    user_id      BIGINT      NOT NULL,
    vendor_admin BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at   DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_vendor_users_user UNIQUE (user_id),
    CONSTRAINT fk_vendor_users_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE CASCADE,
    CONSTRAINT fk_vendor_users_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_vendor_users_vendor (vendor_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

INSERT INTO permissions (code, description, module, created_at, updated_at) VALUES
 ('VENDOR_VIEW',             'View vendors, their documents, bank details (masked), agreements, users and history', 'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_UPDATE',           'Edit vendor profile, KYC data, documents and bank details',                          'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_REVIEW',           'Verify documents and approve or reject vendor registrations',                         'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_STATUS',           'Suspend, reactivate and blacklist vendors; assign and change empanelment tiers',      'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_USER_MANAGE',      'Manage the user accounts of a vendor agency',                                         'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_AGREEMENT_MANAGE', 'Create, edit and terminate vendor agreements',                                        'VENDOR', NOW(6), NOW(6)),
 ('VENDOR_BANK_REVEAL',      'Reveal the full bank account number of a vendor (audited)',                           'VENDOR', NOW(6), NOW(6));

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'SUPER_ADMIN' AND p.module = 'VENDOR';

-- ADMIN: "View permitted"
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'VENDOR_VIEW' WHERE r.name = 'ADMIN';
