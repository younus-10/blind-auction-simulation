-- =====================================================================
-- BLIND AUCTION SIMULATION — MySQL Relational Database Schema
-- Compatible with MySQL 8.x and MySQL Workbench
-- =====================================================================

CREATE DATABASE IF NOT EXISTS blind_auction_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE blind_auction_db;

-- ---------------------------------------------------------------------
-- 1. USERS TABLE
-- Stores both Administrators (ROLE_ADMIN) and Bidders (ROLE_BIDDER)
-- Passwords are stored strictly as BCrypt hashes.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(120)    NOT NULL,
    email       VARCHAR(160)    NOT NULL,
    phone       VARCHAR(25)     NULL,
    password    VARCHAR(255)    NOT NULL,
    role        VARCHAR(20)     NOT NULL,
    enabled     BOOLEAN         NOT NULL DEFAULT TRUE,
    bio         VARCHAR(500)    NULL,
    created_at  DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('ROLE_ADMIN', 'ROLE_BIDDER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2. AUCTIONS TABLE
-- Stores auction listings, schedules, statuses, and optimistic lock version.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auctions (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    title           VARCHAR(180)    NOT NULL,
    item_name       VARCHAR(160)    NOT NULL,
    category        VARCHAR(80)     NULL,
    description     TEXT            NOT NULL,
    image_url       VARCHAR(500)    NULL,
    starting_bid    DECIMAL(15,2)   NOT NULL,
    start_time      DATETIME(6)     NOT NULL,
    end_time        DATETIME(6)     NOT NULL,
    status          VARCHAR(20)     NOT NULL,
    published       BOOLEAN         NOT NULL DEFAULT TRUE,
    version         BIGINT          NOT NULL DEFAULT 0,
    created_by_id   BIGINT          NULL,
    created_at      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_auctions_created_by FOREIGN KEY (created_by_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_auctions_status CHECK (status IN ('UPCOMING', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_auctions_starting_bid CHECK (starting_bid > 0),
    CONSTRAINT chk_auctions_time_window CHECK (end_time > start_time),
    INDEX idx_auctions_status_end (status, end_time),
    INDEX idx_auctions_status_start (status, start_time),
    INDEX idx_auctions_published (published)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3. BIDS TABLE
-- Stores every secret bid submitted by bidders.
-- Only the latest valid bid per (auction, bidder) has is_active = TRUE.
-- Previous bids remain stored with is_active = FALSE for full history.
-- DATETIME(6) gives microsecond precision for earliest-submission tie-breaking.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS bids (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    auction_id      BIGINT          NOT NULL,
    bidder_id       BIGINT          NOT NULL,
    amount          DECIMAL(15,2)   NOT NULL,
    is_active       BOOLEAN         NOT NULL DEFAULT TRUE,
    note            VARCHAR(250)    NULL,
    submitted_at    DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_bids_auction FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
    CONSTRAINT fk_bids_bidder FOREIGN KEY (bidder_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_bids_amount CHECK (amount > 0),
    INDEX idx_bids_auction_bidder_active (auction_id, bidder_id, is_active),
    INDEX idx_bids_auction_active_rank (auction_id, is_active, amount, submitted_at),
    INDEX idx_bids_bidder_submitted (bidder_id, submitted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 4. AUCTION_RESULTS TABLE
-- Stores the finalized winner after an auction closes.
-- UNIQUE constraint on auction_id guarantees a result is saved exactly once.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auction_results (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    auction_id          BIGINT          NOT NULL,
    winner_id           BIGINT          NULL,
    winning_bid_id      BIGINT          NULL,
    winning_amount      DECIMAL(15,2)   NULL,
    total_bids          INT             NOT NULL DEFAULT 0,
    total_bidders       INT             NOT NULL DEFAULT 0,
    has_winner          BOOLEAN         NOT NULL DEFAULT FALSE,
    tie_break_applied   BOOLEAN         NOT NULL DEFAULT FALSE,
    summary_message     VARCHAR(255)    NOT NULL,
    determined_at       DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_auction_results_auction UNIQUE (auction_id),
    CONSTRAINT fk_results_auction FOREIGN KEY (auction_id) REFERENCES auctions(id) ON DELETE CASCADE,
    CONSTRAINT fk_results_winner FOREIGN KEY (winner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_results_winning_bid FOREIGN KEY (winning_bid_id) REFERENCES bids(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
