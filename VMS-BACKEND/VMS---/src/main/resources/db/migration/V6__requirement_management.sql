-- Module 4 (Requirement Management): tables 17 (requirements), 18 (requirement_skills),
-- 19 (requirement_approvals), 20 (approval_levels), 21 (requirement_history),
-- 39 (documents) and 51 (master_data).

-- 51. Configurable master values (skills, locations, work modes, employment types, education, notice periods, currencies).
CREATE TABLE master_data (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    category    VARCHAR(50)  NOT NULL,
    code        VARCHAR(80)  NOT NULL,
    label       VARCHAR(150) NOT NULL,
    description VARCHAR(255) NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    created_by  BIGINT       NULL,
    updated_by  BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_master_data_category_code UNIQUE (category, code),
    INDEX idx_master_data_category (category, active, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 39. General document metadata (shared across modules; first used by M4 requirement attachments).
CREATE TABLE documents (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    entity_type       VARCHAR(40)  NOT NULL,
    entity_id         BIGINT       NOT NULL,
    document_type     VARCHAR(40)  NOT NULL,
    file_name         VARCHAR(255) NOT NULL,
    storage_key       VARCHAR(255) NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    checksum          CHAR(64)     NOT NULL,
    description       VARCHAR(255) NULL,
    uploaded_at       DATETIME(6)  NOT NULL,
    uploaded_by       BIGINT       NULL,
    uploaded_by_email VARCHAR(190) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_documents_storage_key UNIQUE (storage_key),
    INDEX idx_documents_entity (entity_type, entity_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 20. Approval sequence configuration (NULL client_id = platform default; non-null = client-specific override).
CREATE TABLE approval_levels (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    client_id        BIGINT       NULL,
    level_order      INT          NOT NULL,
    level_name       VARCHAR(100) NOT NULL,
    approver_type    VARCHAR(30)  NOT NULL,
    approver_user_id BIGINT       NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    created_by       BIGINT       NULL,
    updated_by       BIGINT       NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_approval_levels_client FOREIGN KEY (client_id) REFERENCES clients (id) ON DELETE CASCADE,
    CONSTRAINT fk_approval_levels_user FOREIGN KEY (approver_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_approval_levels_client (client_id, active, level_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 17. Hiring requirements (clients -> requirements: 1:N).
CREATE TABLE requirements (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    requirement_code       VARCHAR(30)   NOT NULL,
    client_id              BIGINT        NOT NULL,
    title                  VARCHAR(200)  NOT NULL,
    department             VARCHAR(100)  NULL,
    job_description        TEXT          NOT NULL,
    responsibilities       TEXT          NULL,
    education_requirement  VARCHAR(150)  NULL,
    certifications         VARCHAR(300)  NULL,
    min_experience_years   DECIMAL(4,1)  NOT NULL,
    max_experience_years   DECIMAL(4,1)  NOT NULL,
    location               VARCHAR(150)  NOT NULL,
    work_mode              VARCHAR(30)   NOT NULL,
    employment_type        VARCHAR(30)   NOT NULL,
    min_ctc                DECIMAL(14,2) NOT NULL,
    max_ctc                DECIMAL(14,2) NOT NULL,
    currency               CHAR(3)       NOT NULL DEFAULT 'INR',
    openings               INT           NOT NULL,
    filled_openings        INT           NOT NULL DEFAULT 0,
    notice_period_days     INT           NOT NULL DEFAULT 30,
    priority               VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    target_date            DATE          NULL,
    status                 VARCHAR(30)   NOT NULL,
    status_reason          VARCHAR(500)  NULL,
    current_approval_level INT           NULL,
    total_approval_levels  INT           NULL,
    approval_cycle         INT           NOT NULL DEFAULT 0,
    submitted_at           DATETIME(6)   NULL,
    submitted_by           BIGINT        NULL,
    approved_at            DATETIME(6)   NULL,
    approved_by            BIGINT        NULL,
    closed_at              DATETIME(6)   NULL,
    closed_by              BIGINT        NULL,
    created_at             DATETIME(6)   NOT NULL,
    updated_at             DATETIME(6)   NOT NULL,
    created_by             BIGINT        NULL,
    updated_by             BIGINT        NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_requirements_code UNIQUE (requirement_code),
    CONSTRAINT fk_requirements_client FOREIGN KEY (client_id) REFERENCES clients (id),
    INDEX idx_requirements_client (client_id, status),
    INDEX idx_requirements_status (status, created_at),
    INDEX idx_requirements_title (title)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 18. Requirement-to-skill mapping (mandatory vs optional).
CREATE TABLE requirement_skills (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    requirement_id    BIGINT       NOT NULL,
    skill_name        VARCHAR(100) NOT NULL,
    skill_type        VARCHAR(20)  NOT NULL,
    min_years         DECIMAL(4,1) NULL,
    proficiency_level VARCHAR(20)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_req_skills_req FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE CASCADE,
    CONSTRAINT uk_req_skills_name UNIQUE (requirement_id, skill_name),
    INDEX idx_req_skills_req (requirement_id, skill_type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 19. Requirement approval records (single-level and multi-level approval tracking).
CREATE TABLE requirement_approvals (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    requirement_id       BIGINT        NOT NULL,
    approval_cycle       INT           NOT NULL DEFAULT 1,
    level_order          INT           NOT NULL,
    level_name           VARCHAR(100)  NOT NULL,
    approver_type        VARCHAR(30)   NOT NULL,
    assigned_approver_id BIGINT        NULL,
    status               VARCHAR(20)   NOT NULL,
    decided_by           BIGINT        NULL,
    decided_by_name      VARCHAR(150)  NULL,
    decided_by_email     VARCHAR(190)  NULL,
    comments             VARCHAR(1000) NULL,
    decided_at           DATETIME(6)   NULL,
    created_at           DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_req_approvals_req FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE CASCADE,
    CONSTRAINT fk_req_approvals_assigned FOREIGN KEY (assigned_approver_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_req_approvals_req (requirement_id, approval_cycle, level_order),
    INDEX idx_req_approvals_status (status, approver_type, assigned_approver_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 21. Requirement changes & approval/status history.
CREATE TABLE requirement_history (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    requirement_id     BIGINT        NOT NULL,
    action             VARCHAR(40)   NOT NULL,
    old_status         VARCHAR(30)   NULL,
    new_status         VARCHAR(30)   NULL,
    field_changes      TEXT          NULL,
    comments           VARCHAR(1000) NULL,
    performed_by       BIGINT        NULL,
    performed_by_name  VARCHAR(150)  NULL,
    performed_by_email VARCHAR(190)  NULL,
    created_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_req_history_req FOREIGN KEY (requirement_id) REFERENCES requirements (id) ON DELETE CASCADE,
    INDEX idx_req_history_req (requirement_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Default platform approval level: single-level Super Admin approval.
INSERT INTO approval_levels (client_id, level_order, level_name, approver_type, approver_user_id, active, created_at, updated_at)
VALUES (NULL, 1, 'Super Admin Approval', 'SUPER_ADMIN', NULL, TRUE, NOW(6), NOW(6));

-- Default configurable master data values.
INSERT INTO master_data (category, code, label, description, sort_order, active, created_at, updated_at) VALUES
 ('SKILL', 'JAVA',         'Java',         'Java programming language',          1,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'SPRING_BOOT',  'Spring Boot',  'Spring Boot framework',              2,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'MICROSERVICES','Microservices','Microservices architecture',         3,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'REACT',        'React',        'React frontend library',             4,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'JAVASCRIPT',   'JavaScript',   'JavaScript / ES6+',                  5,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'TYPESCRIPT',   'TypeScript',   'TypeScript language',                6,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'PYTHON',       'Python',       'Python programming language',        7,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'SQL',          'SQL',          'Relational SQL querying',            8,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'MYSQL',        'MySQL',        'MySQL database',                     9,  TRUE, NOW(6), NOW(6)),
 ('SKILL', 'POSTGRESQL',   'PostgreSQL',   'PostgreSQL database',                10, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'AWS',          'AWS',          'Amazon Web Services',                11, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'DOCKER',       'Docker',       'Containerization with Docker',       12, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'KUBERNETES',   'Kubernetes',   'Kubernetes orchestration',           13, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'REST_API',     'REST APIs',    'RESTful API design',                 14, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'NODE_JS',      'Node.js',      'Node.js runtime',                    15, TRUE, NOW(6), NOW(6)),
 ('SKILL', 'QA_AUTOMATION','QA Automation','Automated testing & Selenium',       16, TRUE, NOW(6), NOW(6)),

 ('LOCATION', 'BENGALURU', 'Bengaluru', 'Bengaluru, India', 1, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'HYDERABAD', 'Hyderabad', 'Hyderabad, India', 2, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'PUNE',      'Pune',      'Pune, India',      3, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'CHENNAI',   'Chennai',   'Chennai, India',   4, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'MUMBAI',    'Mumbai',    'Mumbai, India',    5, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'DELHI_NCR', 'Delhi NCR', 'Delhi NCR, India', 6, TRUE, NOW(6), NOW(6)),
 ('LOCATION', 'REMOTE',    'Remote',    'Remote location',  7, TRUE, NOW(6), NOW(6)),

 ('WORK_MODE', 'ONSITE', 'On-site', 'Work from client office',         1, TRUE, NOW(6), NOW(6)),
 ('WORK_MODE', 'REMOTE', 'Remote',  'Fully remote work mode',          2, TRUE, NOW(6), NOW(6)),
 ('WORK_MODE', 'HYBRID', 'Hybrid',  'Mix of on-site and remote days',  3, TRUE, NOW(6), NOW(6)),

 ('EMPLOYMENT_TYPE', 'FULL_TIME',        'Full-time',        'Permanent full-time employment', 1, TRUE, NOW(6), NOW(6)),
 ('EMPLOYMENT_TYPE', 'CONTRACT',         'Contract',         'Fixed-term contract engagement', 2, TRUE, NOW(6), NOW(6)),
 ('EMPLOYMENT_TYPE', 'CONTRACT_TO_HIRE', 'Contract-to-Hire', 'Contract with conversion option',3, TRUE, NOW(6), NOW(6)),
 ('EMPLOYMENT_TYPE', 'PART_TIME',        'Part-time',        'Part-time engagement',           4, TRUE, NOW(6), NOW(6)),
 ('EMPLOYMENT_TYPE', 'INTERNSHIP',       'Internship',       'Internship engagement',          5, TRUE, NOW(6), NOW(6)),

 ('EDUCATION', 'BTECH_BE',      'B.Tech / B.E.',       'Bachelor of Technology / Engineering', 1, TRUE, NOW(6), NOW(6)),
 ('EDUCATION', 'MCA_MTECH',     'MCA / M.Tech',        'Master of Computer Applications / Tech',2, TRUE, NOW(6), NOW(6)),
 ('EDUCATION', 'BCA_BSC',       'BCA / B.Sc (CS/IT)',  'Bachelor in Computer Science / IT',    3, TRUE, NOW(6), NOW(6)),
 ('EDUCATION', 'ANY_GRADUATE',  'Any Graduate',        'Any recognized graduate degree',       4, TRUE, NOW(6), NOW(6)),
 ('EDUCATION', 'POST_GRADUATE', 'MBA / Post Graduate', 'Any post-graduate degree',             5, TRUE, NOW(6), NOW(6)),
 ('EDUCATION', 'DIPLOMA',       'Diploma',             'Technical diploma',                    6, TRUE, NOW(6), NOW(6)),

 ('NOTICE_PERIOD', '0',  'Immediate', '0 days (Immediate joiner)', 1, TRUE, NOW(6), NOW(6)),
 ('NOTICE_PERIOD', '15', '15 Days',   'Up to 15 days notice',      2, TRUE, NOW(6), NOW(6)),
 ('NOTICE_PERIOD', '30', '30 Days',   'Up to 30 days notice',      3, TRUE, NOW(6), NOW(6)),
 ('NOTICE_PERIOD', '45', '45 Days',   'Up to 45 days notice',      4, TRUE, NOW(6), NOW(6)),
 ('NOTICE_PERIOD', '60', '60 Days',   'Up to 60 days notice',      5, TRUE, NOW(6), NOW(6)),
 ('NOTICE_PERIOD', '90', '90 Days',   'Up to 90 days notice',      6, TRUE, NOW(6), NOW(6)),

 ('CURRENCY', 'INR', 'INR', 'Indian Rupee',       1, TRUE, NOW(6), NOW(6)),
 ('CURRENCY', 'USD', 'USD', 'US Dollar',          2, TRUE, NOW(6), NOW(6)),
 ('CURRENCY', 'EUR', 'EUR', 'Euro',               3, TRUE, NOW(6), NOW(6)),
 ('CURRENCY', 'GBP', 'GBP', 'British Pound',      4, TRUE, NOW(6), NOW(6)),
 ('CURRENCY', 'AED', 'AED', 'UAE Dirham',         5, TRUE, NOW(6), NOW(6)),
 ('CURRENCY', 'SGD', 'SGD', 'Singapore Dollar',   6, TRUE, NOW(6), NOW(6));

-- Module 4 permissions
INSERT INTO permissions (code, description, module, created_at, updated_at) VALUES
 ('REQUIREMENT_VIEW',           'View all hiring requirements, approvals and history',  'REQUIREMENT', NOW(6), NOW(6)),
 ('REQUIREMENT_CREATE',         'Create and edit hiring requirements for clients',      'REQUIREMENT', NOW(6), NOW(6)),
 ('REQUIREMENT_APPROVE',        'Approve or reject pending hiring requirements',        'REQUIREMENT', NOW(6), NOW(6)),
 ('REQUIREMENT_STATUS',         'Put requirements on hold, reopen or close them',       'REQUIREMENT', NOW(6), NOW(6)),
 ('REQUIREMENT_VIEW_ALLOCATED', 'View requirements allocated to a vendor',              'REQUIREMENT', NOW(6), NOW(6)),
 ('APPROVAL_CONFIG_MANAGE',     'Configure single-level and multi-level approval flows','REQUIREMENT', NOW(6), NOW(6)),
 ('MASTER_DATA_MANAGE',         'Manage configurable master data values',               'MASTER_DATA', NOW(6), NOW(6));

-- SUPER_ADMIN gets all new permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'SUPER_ADMIN' AND p.module IN ('REQUIREMENT', 'MASTER_DATA');

-- ADMIN: view/manage permitted requirements and master data (not REQUIREMENT_APPROVE by default)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('REQUIREMENT_VIEW', 'REQUIREMENT_STATUS', 'MASTER_DATA_MANAGE')
WHERE r.name = 'ADMIN';

-- VENDOR: view allocated requirements only
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'REQUIREMENT_VIEW_ALLOCATED'
WHERE r.name = 'VENDOR';
