-- =============================================================================
-- KrishiSetu - Farmer Loan Management System
-- MySQL 8 Database Schema (Idempotent Setup)
-- Charset: utf8mb4 (Full Hindi Devanagari + Emoji support)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS farmer_loan_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE farmer_loan_db;

-- 1. USERS (Authentication & RBAC)
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name       VARCHAR(120) NOT NULL,
    email           VARCHAR(160) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    role            ENUM('FARMER', 'ADMIN') NOT NULL DEFAULT 'FARMER',
    language_pref   VARCHAR(5)   NOT NULL DEFAULT 'en',
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_phone UNIQUE (phone),
    CONSTRAINT chk_users_lang CHECK (language_pref IN ('en', 'hi'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_users_role ON users (role);
CREATE INDEX idx_users_active ON users (active);

-- 2. FARMER PROFILES (Extended KYC, land & bank metadata; sensitive IDs masked)
CREATE TABLE IF NOT EXISTS farmer_profiles (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id              BIGINT         NOT NULL,
    father_name          VARCHAR(120)   NULL,
    village              VARCHAR(100)   NULL,
    district             VARCHAR(100)   NULL,
    state                VARCHAR(100)   NULL,
    pincode              VARCHAR(10)    NULL,
    address              VARCHAR(300)   NULL,
    land_area_acres      DECIMAL(10,2)  NULL,
    primary_crop         VARCHAR(100)   NULL,
    soil_type            VARCHAR(60)    NULL,
    annual_income        DECIMAL(14,2)  NULL,
    id_type              VARCHAR(30)    NULL,
    id_number_masked     VARCHAR(40)    NULL,
    bank_name            VARCHAR(120)   NULL,
    account_holder       VARCHAR(120)   NULL,
    bank_account_masked  VARCHAR(40)    NULL,
    ifsc_code            VARCHAR(20)    NULL,
    kcc_number           VARCHAR(40)    NULL,
    created_at           DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_farmer_profile_user UNIQUE (user_id),
    CONSTRAINT fk_farmer_profile_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT chk_farmer_land_nonneg CHECK (land_area_acres IS NULL OR land_area_acres >= 0),
    CONSTRAINT chk_farmer_income_nonneg CHECK (annual_income IS NULL OR annual_income >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_farmer_district ON farmer_profiles (district);
CREATE INDEX idx_farmer_state ON farmer_profiles (state);

-- 3. LOAN APPLICATIONS
CREATE TABLE IF NOT EXISTS loan_applications (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_no     VARCHAR(40)    NOT NULL,
    farmer_id          BIGINT         NOT NULL,
    loan_type          ENUM('CROP_LOAN', 'EQUIPMENT_LOAN', 'IRRIGATION_LOAN', 'DAIRY_LIVESTOCK', 'LAND_DEVELOPMENT', 'SEED_FERTILIZER') NOT NULL,
    requested_amount   DECIMAL(14,2)  NOT NULL,
    sanctioned_amount  DECIMAL(14,2)  NULL,
    tenure_months      INT            NOT NULL,
    interest_rate      DECIMAL(5,2)   NOT NULL,
    purpose            VARCHAR(500)   NOT NULL,
    harvest_season     VARCHAR(60)    NULL,
    collateral_details VARCHAR(300)   NULL,
    status             ENUM('PENDING', 'UNDER_REVIEW', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    admin_remarks      VARCHAR(500)   NULL,
    reviewed_by        BIGINT         NULL,
    reviewed_at        DATETIME(6)    NULL,
    created_at         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_loan_app_no UNIQUE (application_no),
    CONSTRAINT fk_loan_app_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_loan_app_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_loan_app_req_amt CHECK (requested_amount > 0),
    CONSTRAINT chk_loan_app_sanc_amt CHECK (sanctioned_amount IS NULL OR sanctioned_amount > 0),
    CONSTRAINT chk_loan_app_tenure CHECK (tenure_months BETWEEN 1 AND 360),
    CONSTRAINT chk_loan_app_rate CHECK (interest_rate >= 0 AND interest_rate <= 40)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_loan_app_farmer ON loan_applications (farmer_id);
CREATE INDEX idx_loan_app_status ON loan_applications (status);
CREATE INDEX idx_loan_app_created ON loan_applications (created_at);

-- 4. LOAN DOCUMENTS (Supporting document uploads stored safely on disk)
CREATE TABLE IF NOT EXISTS loan_documents (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    application_id    BIGINT       NOT NULL,
    uploaded_by       BIGINT       NOT NULL,
    doc_type          VARCHAR(60)  NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename   VARCHAR(120) NOT NULL,
    content_type      VARCHAR(120) NOT NULL,
    file_size_bytes   BIGINT       NOT NULL,
    uploaded_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_loan_doc_stored UNIQUE (stored_filename),
    CONSTRAINT fk_loan_doc_app FOREIGN KEY (application_id) REFERENCES loan_applications (id) ON DELETE CASCADE,
    CONSTRAINT fk_loan_doc_user FOREIGN KEY (uploaded_by) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_loan_doc_size CHECK (file_size_bytes > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_loan_doc_app ON loan_documents (application_id);

-- 5. LOAN ACCOUNTS (Created automatically upon admin approval)
CREATE TABLE IF NOT EXISTS loan_accounts (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_account_no     VARCHAR(40)   NOT NULL,
    application_id      BIGINT        NOT NULL,
    farmer_id           BIGINT        NOT NULL,
    principal_amount    DECIMAL(14,2) NOT NULL,
    interest_rate       DECIMAL(5,2)  NOT NULL,
    tenure_months       INT           NOT NULL,
    monthly_emi         DECIMAL(14,2) NOT NULL,
    total_interest      DECIMAL(14,2) NOT NULL,
    total_repayment     DECIMAL(14,2) NOT NULL,
    outstanding_balance DECIMAL(14,2) NOT NULL,
    total_paid          DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    disbursed_date      DATE          NOT NULL,
    first_emi_date      DATE          NOT NULL,
    maturity_date       DATE          NOT NULL,
    status              ENUM('ACTIVE', 'CLOSED', 'OVERDUE', 'DEFAULTED') NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_loan_acc_no UNIQUE (loan_account_no),
    CONSTRAINT uq_loan_acc_app UNIQUE (application_id),
    CONSTRAINT fk_loan_acc_app FOREIGN KEY (application_id) REFERENCES loan_applications (id) ON DELETE RESTRICT,
    CONSTRAINT fk_loan_acc_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_loan_acc_principal CHECK (principal_amount > 0),
    CONSTRAINT chk_loan_acc_balance CHECK (outstanding_balance >= 0),
    CONSTRAINT chk_loan_acc_paid CHECK (total_paid >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_loan_acc_farmer ON loan_accounts (farmer_id);
CREATE INDEX idx_loan_acc_status ON loan_accounts (status);

-- 6. EMI SCHEDULES (Month-wise reducing-balance schedule)
CREATE TABLE IF NOT EXISTS emi_schedules (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    loan_account_id     BIGINT        NOT NULL,
    installment_no      INT           NOT NULL,
    due_date            DATE          NOT NULL,
    opening_balance     DECIMAL(14,2) NOT NULL,
    emi_amount          DECIMAL(14,2) NOT NULL,
    principal_component DECIMAL(14,2) NOT NULL,
    interest_component  DECIMAL(14,2) NOT NULL,
    closing_balance     DECIMAL(14,2) NOT NULL,
    late_fee            DECIMAL(14,2) NOT NULL DEFAULT 0.00,
    status              ENUM('PENDING', 'PAID', 'OVERDUE') NOT NULL DEFAULT 'PENDING',
    paid_at             DATETIME(6)   NULL,
    CONSTRAINT uq_emi_loan_inst UNIQUE (loan_account_id, installment_no),
    CONSTRAINT fk_emi_loan_account FOREIGN KEY (loan_account_id) REFERENCES loan_accounts (id) ON DELETE CASCADE,
    CONSTRAINT chk_emi_inst_pos CHECK (installment_no >= 1),
    CONSTRAINT chk_emi_amt_pos CHECK (emi_amount > 0),
    CONSTRAINT chk_emi_late_nonneg CHECK (late_fee >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_emi_due_date ON emi_schedules (due_date);
CREATE INDEX idx_emi_status ON emi_schedules (status);
CREATE INDEX idx_emi_loan_status ON emi_schedules (loan_account_id, status);

-- 7. PAYMENTS (Verified Razorpay TEST & authorized manual bank/cash records)
CREATE TABLE IF NOT EXISTS payments (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    receipt_no          VARCHAR(40)   NOT NULL,
    loan_account_id     BIGINT        NOT NULL,
    emi_schedule_id     BIGINT        NOT NULL,
    farmer_id           BIGINT        NOT NULL,
    amount              DECIMAL(14,2) NOT NULL,
    payment_method      ENUM('RAZORPAY', 'CASH', 'UPI', 'NEFT', 'CHEQUE') NOT NULL,
    razorpay_order_id   VARCHAR(100)  NULL,
    razorpay_payment_id VARCHAR(100)  NULL,
    razorpay_signature  VARCHAR(256)  NULL,
    external_reference  VARCHAR(120)  NULL,
    status              ENUM('CREATED', 'VERIFIED', 'FAILED', 'REFUNDED') NOT NULL DEFAULT 'CREATED',
    verified_by         BIGINT        NULL,
    verification_note   VARCHAR(300)  NULL,
    paid_at             DATETIME(6)   NULL,
    created_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_payment_receipt UNIQUE (receipt_no),
    CONSTRAINT uq_payment_rzp_order UNIQUE (razorpay_order_id),
    CONSTRAINT uq_payment_rzp_id UNIQUE (razorpay_payment_id),
    CONSTRAINT uq_payment_ext_ref UNIQUE (external_reference),
    CONSTRAINT fk_payment_loan FOREIGN KEY (loan_account_id) REFERENCES loan_accounts (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payment_emi FOREIGN KEY (emi_schedule_id) REFERENCES emi_schedules (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payment_farmer FOREIGN KEY (farmer_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_payment_verifier FOREIGN KEY (verified_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_payment_amt_pos CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_payment_farmer ON payments (farmer_id);
CREATE INDEX idx_payment_loan ON payments (loan_account_id);
CREATE INDEX idx_payment_emi ON payments (emi_schedule_id);
CREATE INDEX idx_payment_status ON payments (status);
CREATE INDEX idx_payment_paid_at ON payments (paid_at);

-- 8. NOTIFICATIONS (In-app + Email delivery log)
CREATE TABLE IF NOT EXISTS notifications (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL,
    title               VARCHAR(160) NOT NULL,
    message             TEXT         NOT NULL,
    type                ENUM('APPLICATION_SUBMITTED', 'LOAN_APPROVED', 'LOAN_REJECTED', 'EMI_DUE_SOON', 'EMI_OVERDUE', 'PAYMENT_SUCCESS', 'PAYMENT_FAILED', 'SYSTEM') NOT NULL,
    related_entity_type VARCHAR(40)  NULL,
    related_entity_id   BIGINT       NULL,
    is_read             BOOLEAN      NOT NULL DEFAULT FALSE,
    email_sent          BOOLEAN      NOT NULL DEFAULT FALSE,
    email_error         VARCHAR(300) NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_notif_user_read ON notifications (user_id, is_read);
CREATE INDEX idx_notif_type_entity ON notifications (type, related_entity_type, related_entity_id);
CREATE INDEX idx_notif_created ON notifications (created_at);

-- 9. AUDIT LOGS (Immutable security & business action trail)
CREATE TABLE IF NOT EXISTS audit_logs (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT       NULL,
    actor_email   VARCHAR(160) NULL,
    action        VARCHAR(80)  NOT NULL,
    entity_type   VARCHAR(50)  NOT NULL,
    entity_id     BIGINT       NULL,
    details       TEXT         NULL,
    ip_address    VARCHAR(64)  NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_audit_actor ON audit_logs (actor_user_id);
CREATE INDEX idx_audit_action ON audit_logs (action);
CREATE INDEX idx_audit_created ON audit_logs (created_at);

-- 10. APP SETTINGS (Configurable reminder schedule & policy metadata)
CREATE TABLE IF NOT EXISTS app_settings (
    setting_key   VARCHAR(80)  PRIMARY KEY,
    setting_value VARCHAR(300) NOT NULL,
    description   VARCHAR(300) NULL,
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO app_settings (setting_key, setting_value, description) VALUES
    ('reminders.enabled', 'true', 'Enable automated upcoming and overdue EMI reminders'),
    ('reminders.days_before_due', '3', 'Send upcoming EMI reminder this many days before due date'),
    ('reminders.email_enabled', 'true', 'Send email reminders via SMTP when SMTP is configured'),
    ('reminders.cron', '0 0 8 * * *', 'Default daily reminder check schedule (8:00 AM server time)'),
    ('loans.late_fee_percent_monthly', '1.0', 'Indicative monthly late fee percentage for overdue EMIs')
ON DUPLICATE KEY UPDATE description = VALUES(description);

-- =============================================================================
-- NOTE ABOUT DEMO ACCOUNTS:
-- No plaintext or weak passwords are stored in setup.sql.
-- When backend starts with app.demo-seed.enabled=true (default true for dev),
-- DataInitializer creates demo Admin & Farmer accounts using BCrypt hashing:
--   Admin  : admin@krishisetu.in  (override via DEMO_ADMIN_PASSWORD)
--   Farmer : farmer@krishisetu.in (override via DEMO_FARMER_PASSWORD)
-- See README.md for exact setup and production hardening instructions.
-- =============================================================================
