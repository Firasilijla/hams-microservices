
-- =========================================================
-- HAMS - Humanitarian Aid Management System
-- ICTS 6302 - Advanced Software Engineering
-- Database Architecture: Microservices
-- Database Engine: MySQL 8.0.16+
-- =========================================================

CREATE DATABASE IF NOT EXISTS hams_beneficiary_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS hams_program_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS hams_distribution_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS hams_reporting_db
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;


-- =========================================================
-- 1. BENEFICIARY DATABASE
-- Features F-01 to F-05
-- =========================================================

USE hams_beneficiary_db;

CREATE TABLE beneficiaries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    beneficiary_code VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    national_id VARCHAR(30),
    date_of_birth DATE,
    gender VARCHAR(20),
    phone VARCHAR(20),
    alternate_phone VARCHAR(20),
    address VARCHAR(255) NOT NULL,
    governorate VARCHAR(100),
    district VARCHAR(100),
    household_size INT NOT NULL DEFAULT 1,
    registration_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_beneficiary_name (full_name),
    INDEX idx_beneficiary_national_id (national_id),
    INDEX idx_beneficiary_phone (phone),
    INDEX idx_beneficiary_status (registration_status),

    CONSTRAINT chk_household_size
        CHECK (household_size >= 1),

    CONSTRAINT chk_beneficiary_gender
        CHECK (gender IS NULL OR gender IN
        ('MALE', 'FEMALE', 'OTHER')),

    CONSTRAINT chk_beneficiary_status
        CHECK (registration_status IN
        ('ACTIVE', 'INACTIVE', 'PENDING'))
);

-- F-05: Possible duplicate detection and review

CREATE TABLE duplicate_reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    beneficiary_id BIGINT NOT NULL,
    possible_duplicate_id BIGINT NOT NULL,
    match_reason VARCHAR(255) NOT NULL,
    match_score DECIMAL(5,2),
    review_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    reviewed_by VARCHAR(100),
    review_notes TEXT,
    reviewed_at DATETIME,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uq_duplicate_pair
        (beneficiary_id, possible_duplicate_id),

    INDEX idx_duplicate_status (review_status),

    CONSTRAINT fk_duplicate_beneficiary
        FOREIGN KEY (beneficiary_id)
        REFERENCES beneficiaries(id),

    CONSTRAINT fk_duplicate_possible
        FOREIGN KEY (possible_duplicate_id)
        REFERENCES beneficiaries(id),

    CONSTRAINT chk_duplicate_score
        CHECK (match_score IS NULL OR
        (match_score >= 0 AND match_score <= 100)),

    CONSTRAINT chk_duplicate_status
        CHECK (review_status IN
        ('PENDING', 'CONFIRMED', 'NOT_DUPLICATE'))
);


-- =========================================================
-- 2. ASSISTANCE PROGRAM DATABASE
-- Feature F-06
-- =========================================================

USE hams_program_db;

CREATE TABLE assistance_programs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    program_code VARCHAR(30) NOT NULL UNIQUE,
    program_name VARCHAR(150) NOT NULL,
    assistance_type VARCHAR(100) NOT NULL,
    description TEXT,
    eligibility_criteria TEXT,
    start_date DATE NOT NULL,
    end_date DATE,
    budget DECIMAL(14,2),
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_program_type (assistance_type),
    INDEX idx_program_status (status),
    INDEX idx_program_dates (start_date, end_date),

    CONSTRAINT chk_program_dates
        CHECK (end_date IS NULL OR end_date >= start_date),

    CONSTRAINT chk_program_budget
        CHECK (budget IS NULL OR budget >= 0),

    CONSTRAINT chk_program_status
        CHECK (status IN
        ('PLANNED', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);


-- =========================================================
-- 3. DISTRIBUTION DATABASE
-- Features F-07 to F-10
-- =========================================================

USE hams_distribution_db;

-- F-07: Distribution lists

CREATE TABLE distribution_lists (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    list_code VARCHAR(30) NOT NULL UNIQUE,
    program_id BIGINT NOT NULL,
    list_name VARCHAR(150) NOT NULL,
    planned_date DATE NOT NULL,
    distribution_location VARCHAR(255),
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_list_program (program_id),
    INDEX idx_list_date (planned_date),
    INDEX idx_list_status (status),

    CONSTRAINT chk_list_status
        CHECK (status IN
        ('DRAFT', 'UNDER_REVIEW', 'APPROVED',
         'COMPLETED', 'CANCELLED'))
);

-- F-07: Beneficiaries included in distribution lists

CREATE TABLE distribution_list_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    distribution_list_id BIGINT NOT NULL,
    beneficiary_id BIGINT NOT NULL,
    eligibility_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    review_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uq_list_beneficiary
        (distribution_list_id, beneficiary_id),

    INDEX idx_list_item_beneficiary (beneficiary_id),

    CONSTRAINT fk_list_item_list
        FOREIGN KEY (distribution_list_id)
        REFERENCES distribution_lists(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_eligibility_status
        CHECK (eligibility_status IN
        ('PENDING', 'ELIGIBLE', 'INELIGIBLE'))
);

-- F-08, F-09 and F-10: Distribution records and history

CREATE TABLE distributions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    distribution_code VARCHAR(30) NOT NULL UNIQUE,
    distribution_list_item_id BIGINT,
    beneficiary_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    assistance_type VARCHAR(100) NOT NULL,
    quantity DECIMAL(10,2) NOT NULL DEFAULT 1,
    unit VARCHAR(50) DEFAULT 'UNIT',
    distribution_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    delivered_by VARCHAR(100),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_distribution_beneficiary (beneficiary_id),
    INDEX idx_distribution_program (program_id),
    INDEX idx_distribution_date (distribution_date),
    INDEX idx_distribution_status (status),

    CONSTRAINT fk_distribution_list_item
        FOREIGN KEY (distribution_list_item_id)
        REFERENCES distribution_list_items(id)
        ON DELETE SET NULL,

    CONSTRAINT chk_distribution_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_distribution_status
        CHECK (status IN
        ('PENDING', 'COMPLETED', 'UNSUCCESSFUL'))
);


-- =========================================================
-- 4. REPORTING DATABASE
-- Features F-11 to F-15
-- =========================================================

USE hams_reporting_db;

-- F-11, F-12 and F-13: Report summaries

CREATE TABLE report_summaries (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_name VARCHAR(150) NOT NULL,
    report_type VARCHAR(50) NOT NULL,
    program_id BIGINT,
    assistance_type VARCHAR(100),
    date_from DATE NOT NULL,
    date_to DATE NOT NULL,
    total_beneficiaries INT NOT NULL DEFAULT 0,
    total_distributions INT NOT NULL DEFAULT 0,
    completed_distributions INT NOT NULL DEFAULT 0,
    pending_distributions INT NOT NULL DEFAULT 0,
    unsuccessful_distributions INT NOT NULL DEFAULT 0,
    generated_by VARCHAR(100),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_report_program (program_id),
    INDEX idx_report_dates (date_from, date_to),

    CONSTRAINT chk_report_dates
        CHECK (date_to >= date_from),

    CONSTRAINT chk_report_totals
        CHECK (
            total_beneficiaries >= 0 AND
            total_distributions >= 0 AND
            completed_distributions >= 0 AND
            pending_distributions >= 0 AND
            unsuccessful_distributions >= 0
        )
);

-- F-15: Data quality review

CREATE TABLE data_quality_issues (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_service VARCHAR(50) NOT NULL,
    source_record_id BIGINT NOT NULL,
    issue_type VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    detected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME,
    reviewed_by VARCHAR(100),
    resolution_notes TEXT,

    INDEX idx_quality_status (status),
    UNIQUE KEY uq_quality_source_issue (source_service, source_record_id, issue_type),
    INDEX idx_quality_service (source_service),
    INDEX idx_quality_severity (severity),

    CONSTRAINT chk_quality_severity
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH')),

    CONSTRAINT chk_quality_status
        CHECK (status IN ('OPEN', 'IN_REVIEW', 'RESOLVED'))
);

-- F-14: Report export history

CREATE TABLE report_exports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_summary_id BIGINT,
    file_name VARCHAR(255) NOT NULL,
    file_format VARCHAR(20) NOT NULL,
    filters_json JSON,
    generated_by VARCHAR(100),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_export_date (generated_at),

    CONSTRAINT fk_export_report
        FOREIGN KEY (report_summary_id)
        REFERENCES report_summaries(id)
        ON DELETE SET NULL,

    CONSTRAINT chk_export_format
        CHECK (file_format IN ('PDF', 'EXCEL', 'CSV'))
);


-- =========================================================
-- 5. SAMPLE DATA - BENEFICIARIES
-- =========================================================

USE hams_beneficiary_db;

INSERT INTO beneficiaries
(beneficiary_code, full_name, national_id, date_of_birth,
 gender, phone, address, governorate, district,
 household_size, registration_status)
VALUES
('BEN-001', 'Ahmed Hassan', '900100001', '1985-04-12',
 'MALE', '0599000001', 'Al-Nasr Street', 'Gaza', 'Gaza City',
 6, 'ACTIVE'),

('BEN-002', 'Mona Khalil', '900100002', '1990-08-20',
 'FEMALE', '0599000002', 'Al-Rimal Area', 'Gaza', 'Gaza City',
 5, 'ACTIVE'),

('BEN-003', 'Omar Saleh', '900100003', '1978-02-15',
 'MALE', '0599000003', 'Jabalia Area', 'North Gaza', 'Jabalia',
 8, 'ACTIVE'),

('BEN-004', 'Sara Mahmoud', '900100004', '1992-11-05',
 'FEMALE', '0599000004', 'Deir Al-Balah', 'Middle Area',
 'Deir Al-Balah', 4, 'ACTIVE'),

('BEN-005', 'Ali Ibrahim', '900100005', '1988-06-30',
 'MALE', '0599000005', 'Khan Younis Area', 'Khan Younis',
 'Khan Younis', 7, 'ACTIVE');

-- A sample possible duplicate for F-05

INSERT INTO duplicate_reviews
(beneficiary_id, possible_duplicate_id, match_reason,
 match_score, review_status)
VALUES
(1, 2, 'Similar contact information - requires manual review',
 65.00, 'PENDING');


-- =========================================================
-- 6. SAMPLE DATA - PROGRAMS
-- =========================================================

USE hams_program_db;

INSERT INTO assistance_programs
(program_code, program_name, assistance_type,
 description, eligibility_criteria, start_date,
 end_date, budget, status)
VALUES
('PRG-001', 'Emergency Food Assistance',
 'FOOD', 'Monthly food assistance for vulnerable households',
 'Registered eligible households',
 '2026-09-01', '2027-03-31', 50000.00, 'ACTIVE'),

('PRG-002', 'Winter Clothing Support',
 'CLOTHING', 'Winter clothing assistance program',
 'Households requiring winter support',
 '2026-10-01', '2027-02-28', 30000.00, 'ACTIVE'),

('PRG-003', 'Emergency Cash Assistance',
 'CASH', 'Financial assistance for vulnerable families',
 'Approved vulnerable households',
 '2026-11-01', '2027-04-30', 80000.00, 'PLANNED');


-- =========================================================
-- 7. SAMPLE DATA - DISTRIBUTIONS
-- =========================================================

USE hams_distribution_db;

INSERT INTO distribution_lists
(list_code, program_id, list_name, planned_date,
 distribution_location, status, created_by)
VALUES
('LIST-001', 1, 'September Food Distribution',
 '2026-09-15', 'Gaza Distribution Center',
 'COMPLETED', 'Sara'),

('LIST-002', 1, 'October Food Distribution',
 '2026-10-15', 'Deir Al-Balah Center',
 'APPROVED', 'Sara'),

('LIST-003', 2, 'Winter Clothing Distribution',
 '2026-11-20', 'North Gaza Center',
 'DRAFT', 'Sara');

INSERT INTO distribution_list_items
(distribution_list_id, beneficiary_id,
 eligibility_status, review_notes)
VALUES
(1, 1, 'ELIGIBLE', 'Verified'),
(1, 2, 'ELIGIBLE', 'Verified'),
(1, 3, 'ELIGIBLE', 'Verified'),
(2, 1, 'ELIGIBLE', 'Verified'),
(2, 4, 'ELIGIBLE', 'Verified'),
(2, 5, 'PENDING', 'Awaiting eligibility review'),
(3, 3, 'ELIGIBLE', 'Verified'),
(3, 5, 'ELIGIBLE', 'Verified');

INSERT INTO distributions
(distribution_code, distribution_list_item_id,
 beneficiary_id, program_id, assistance_type,
 quantity, unit, distribution_date, status, delivered_by)
VALUES
('DST-001', 1, 1, 1, 'FOOD', 2, 'FOOD_PACKAGE',
 '2026-09-15', 'COMPLETED', 'Distribution Team A'),

('DST-002', 2, 2, 1, 'FOOD', 1, 'FOOD_PACKAGE',
 '2026-09-15', 'COMPLETED', 'Distribution Team A'),

('DST-003', 3, 3, 1, 'FOOD', 2, 'FOOD_PACKAGE',
 '2026-09-15', 'UNSUCCESSFUL', 'Distribution Team A'),

('DST-004', 4, 1, 1, 'FOOD', 2, 'FOOD_PACKAGE',
 '2026-10-15', 'PENDING', 'Distribution Team B'),

('DST-005', 5, 4, 1, 'FOOD', 1, 'FOOD_PACKAGE',
 '2026-10-15', 'COMPLETED', 'Distribution Team B');


-- =========================================================
-- 8. SAMPLE DATA - REPORTING
-- =========================================================

USE hams_reporting_db;

INSERT INTO report_summaries
(report_name, report_type, program_id, assistance_type,
 date_from, date_to, total_beneficiaries,
 total_distributions, completed_distributions,
 pending_distributions, unsuccessful_distributions,
 generated_by)
VALUES
('September Food Distribution Report',
 'DISTRIBUTION', 1, 'FOOD',
 '2026-09-01', '2026-09-30',
 3, 3, 2, 0, 1, 'Omar');

INSERT INTO data_quality_issues
(source_service, source_record_id, issue_type,
 description, severity, status)
VALUES
('DISTRIBUTION', 3, 'UNSUCCESSFUL_DISTRIBUTION',
 'Distribution was not completed and requires follow-up',
 'MEDIUM', 'OPEN'),

('DISTRIBUTION', 4, 'PENDING_DISTRIBUTION',
 'Distribution is still pending',
 'LOW', 'OPEN');

INSERT INTO report_exports
(report_summary_id, file_name, file_format, generated_by)
VALUES
(1, 'september_food_report.pdf', 'PDF', 'Omar');


-- =========================================================
-- 9. VERIFICATION QUERIES
-- =========================================================

SHOW DATABASES;

USE hams_beneficiary_db;
SHOW TABLES;
SELECT * FROM beneficiaries;

USE hams_program_db;
SHOW TABLES;
SELECT * FROM assistance_programs;

USE hams_distribution_db;
SHOW TABLES;
SELECT * FROM distribution_lists;
SELECT * FROM distribution_list_items;
SELECT * FROM distributions;

USE hams_reporting_db;
SHOW TABLES;
SELECT * FROM report_summaries;
SELECT * FROM data_quality_issues;
SELECT * FROM report_exports;




CREATE DATABASE IF NOT EXISTS hams_identity_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE hams_identity_db;

CREATE TABLE IF NOT EXISTS staff_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

-- HamsLocal!8vR3mT26
