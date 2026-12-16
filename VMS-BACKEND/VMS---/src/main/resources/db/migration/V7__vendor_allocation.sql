-- Module 5 (Vendor Allocation): tables 22 (allocations), 23 (allocation_rules), plus
-- vendor_capabilities (the skills / locations each vendor is "configured" for, used by matching)
-- and allocation_history (allocation lifecycle trail). Also uses 12 (vendors), 17 (requirements), 49 (audit_logs).

-- 23. Vendor matching rules: one active rule set drives suggestions, defaults and the reallocation policy.
CREATE TABLE allocation_rules (
    id                          BIGINT       NOT NULL AUTO_INCREMENT,
    rule_name                   VARCHAR(100) NOT NULL,
    skill_weight                INT          NOT NULL DEFAULT 50,
    location_weight             INT          NOT NULL DEFAULT 20,
    tier_weight                 INT          NOT NULL DEFAULT 15,
    performance_weight          INT          NOT NULL DEFAULT 15,
    min_match_score             INT          NOT NULL DEFAULT 50,
    min_tier                    VARCHAR(10)  NULL,
    min_performance_score       INT          NOT NULL DEFAULT 0,
    require_skill_overlap       BOOLEAN      NOT NULL DEFAULT TRUE,
    default_response_hours      INT          NOT NULL DEFAULT 48,
    default_sla_hours           INT          NOT NULL DEFAULT 72,
    default_submission_cap      INT          NOT NULL DEFAULT 10,
    max_vendors_per_requirement INT          NOT NULL DEFAULT 5,
    reallocation_policy         VARCHAR(10)  NOT NULL DEFAULT 'MANUAL',
    max_auto_reallocations      INT          NOT NULL DEFAULT 2,
    active                      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at                  DATETIME(6)  NOT NULL,
    updated_at                  DATETIME(6)  NOT NULL,
    created_by                  BIGINT       NULL,
    updated_by                  BIGINT       NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Skills and locations each vendor is configured to serve (matched against requirement skills / location).
CREATE TABLE vendor_capabilities (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    vendor_id        BIGINT       NOT NULL,
    capability_type  VARCHAR(20)  NOT NULL,
    capability_value VARCHAR(100) NOT NULL,
    created_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_vendor_caps_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id) ON DELETE CASCADE,
    CONSTRAINT uk_vendor_caps UNIQUE (vendor_id, capability_type, capability_value),
    INDEX idx_vendor_caps_type (capability_type, capability_value)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 22. Vendor allocations (requirement -> vendor). One requirement can go to many vendors and one vendor can hold many allocations.
CREATE TABLE allocations (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    requirement_id       BIGINT        NOT NULL,
    vendor_id            BIGINT        NOT NULL,
    status               VARCHAR(20)   NOT NULL,
    submission_deadline  DATE          NOT NULL,
    response_deadline    DATETIME(6)   NOT NULL,
    sla_hours            INT           NOT NULL,
    sla_due_at           DATETIME(6)   NULL,
    sla_breached_at      DATETIME(6)   NULL,
    submission_cap       INT           NOT NULL,
    submissions_count    INT           NOT NULL DEFAULT 0,
    match_score          INT           NULL,
    notes                VARCHAR(1000) NULL,
    allocated_by         BIGINT        NULL,
    allocated_at         DATETIME(6)   NOT NULL,
    responded_at         DATETIME(6)   NULL,
    responded_by         BIGINT        NULL,
    decline_reason       VARCHAR(500)  NULL,
    status_reason        VARCHAR(500)  NULL,
    status_changed_at    DATETIME(6)   NOT NULL,
    reallocated_from_id  BIGINT        NULL,
    reallocation_depth   INT           NOT NULL DEFAULT 0,
    -- 1 while the allocation is live (PENDING / ACCEPTED), NULL otherwise: lets the database itself refuse a
    -- second live allocation of the same requirement to the same vendor (NULLs never collide in a unique index).
    active_key           TINYINT GENERATED ALWAYS AS (CASE WHEN status IN ('PENDING', 'ACCEPTED') THEN 1 ELSE NULL END) STORED,
    created_at           DATETIME(6)   NOT NULL,
    updated_at           DATETIME(6)   NOT NULL,
    created_by           BIGINT        NULL,
    updated_by           BIGINT        NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_alloc_requirement FOREIGN KEY (requirement_id) REFERENCES requirements (id),
    CONSTRAINT fk_alloc_vendor FOREIGN KEY (vendor_id) REFERENCES vendors (id),
    CONSTRAINT fk_alloc_realloc_from FOREIGN KEY (reallocated_from_id) REFERENCES allocations (id),
    CONSTRAINT uk_alloc_live UNIQUE (requirement_id, vendor_id, active_key),
    INDEX idx_alloc_vendor_status (vendor_id, status),
    INDEX idx_alloc_requirement_status (requirement_id, status),
    INDEX idx_alloc_response_due (status, response_deadline),
    INDEX idx_alloc_sla_due (status, sla_due_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Allocation history: every allocation, response, revocation, expiry, change of terms and reallocation.
CREATE TABLE allocation_history (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    allocation_id      BIGINT        NOT NULL,
    action             VARCHAR(40)   NOT NULL,
    old_status         VARCHAR(20)   NULL,
    new_status         VARCHAR(20)   NULL,
    comments           VARCHAR(1000) NULL,
    performed_by       BIGINT        NULL,
    performed_by_name  VARCHAR(150)  NULL,
    performed_by_email VARCHAR(190)  NULL,
    created_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_alloc_history_alloc FOREIGN KEY (allocation_id) REFERENCES allocations (id) ON DELETE CASCADE,
    INDEX idx_alloc_history_alloc (allocation_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Default matching rule set.
INSERT INTO allocation_rules (rule_name, created_at, updated_at) VALUES ('Default vendor matching rules', NOW(6), NOW(6));

-- Module 5 permissions
INSERT INTO permissions (code, description, module, created_at, updated_at) VALUES
 ('ALLOCATION_VIEW',        'View all vendor allocations, SLA tracking and allocation history',  'ALLOCATION', NOW(6), NOW(6)),
 ('ALLOCATION_CREATE',      'See vendor suggestions and allocate requirements to vendors',       'ALLOCATION', NOW(6), NOW(6)),
 ('ALLOCATION_MANAGE',      'Revoke, reallocate and change terms of vendor allocations',         'ALLOCATION', NOW(6), NOW(6)),
 ('ALLOCATION_RULE_MANAGE', 'Configure vendor matching rules and vendor skills / locations',     'ALLOCATION', NOW(6), NOW(6)),
 ('ALLOCATION_RESPOND',     'Accept or decline allocations offered to the vendor agency',        'ALLOCATION', NOW(6), NOW(6)),
 ('ALLOCATION_VIEW_OWN',    'View the vendor agency''s own allocations',                         'ALLOCATION', NOW(6), NOW(6));

-- SUPER_ADMIN: Full
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN' AND p.module = 'ALLOCATION';

-- ADMIN: Create / manage (rule configuration stays with the Super Admin unless granted from Roles & Permissions)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('ALLOCATION_VIEW', 'ALLOCATION_CREATE', 'ALLOCATION_MANAGE')
WHERE r.name = 'ADMIN';

-- VENDOR: Accept / decline and view own allocations
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('ALLOCATION_RESPOND', 'ALLOCATION_VIEW_OWN')
WHERE r.name = 'VENDOR';

-- CLIENT: view access is by company ownership (like requirements), so no permission rows are needed.
