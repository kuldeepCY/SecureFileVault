-- =========================================================
-- Secure File Vault — Database Schema
-- =========================================================
-- Run this file once in MySQL to create the database and tables.
-- Command: mysql -u root -p < schema.sql

CREATE DATABASE IF NOT EXISTS secure_file_vault;
USE secure_file_vault;

-- -----------------------------------------------------------
-- Table: users
-- Stores login credentials. We NEVER store the raw password —
-- only a BCrypt hash of it (password_hash column).
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id        INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,   -- BCrypt hash, NOT plain text
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- -----------------------------------------------------------
-- Table: files
-- Stores metadata about each uploaded file. The actual file
-- content will live on disk (encrypted); this table just
-- tracks who owns which file and basic details.
-- We'll use this table fully starting Week 2 (encryption).
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS files (
    file_id        INT AUTO_INCREMENT PRIMARY KEY,
    user_id        INT NOT NULL,
    original_name  VARCHAR(255) NOT NULL,
    stored_path    VARCHAR(500) NOT NULL,   -- path to the encrypted file on disk
    file_hash      VARCHAR(64),             -- SHA-256 hash for integrity check (Week 3)
    uploaded_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

-- -----------------------------------------------------------
-- Table: activity_log
-- Records every important action: register, login attempts
-- (success or fail), uploads, downloads. This becomes your
-- "audit trail" feature — good talking point in interviews.
-- -----------------------------------------------------------
CREATE TABLE IF NOT EXISTS activity_log (
    log_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT,                         -- can be NULL if login failed (unknown username)
    username_attempted VARCHAR(50),          -- useful for tracking failed login attempts
    action      VARCHAR(50)  NOT NULL,       -- e.g. 'REGISTER', 'LOGIN_SUCCESS', 'LOGIN_FAILED', 'UPLOAD', 'DOWNLOAD'
    details     VARCHAR(255),
    logged_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);
