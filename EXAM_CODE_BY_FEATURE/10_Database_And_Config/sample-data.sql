-- =====================================================================
-- BLIND AUCTION SIMULATION — Optional MySQL Workbench Reference Seed
-- Note: The Spring Boot app also runs DataInitializer automatically on
-- startup (when enabled via app.seed.enabled=true) with proper BCrypt
-- hashes and relative live dates so active/upcoming/completed demos
-- always work immediately!
--
-- Default demo credentials created by DataInitializer:
--   Admin  : admin@blindauction.edu   / Admin@123
--   Bidder : ananya@example.com       / Bidder@123
--   Bidder : rohan@example.com        / Bidder@123
--   Bidder : priya@example.com        / Bidder@123
-- =====================================================================

USE blind_auction_db;

-- Useful inspection queries for MySQL Workbench during project viva:

-- 1. View all registered users and roles
-- SELECT id, full_name, email, role, enabled, created_at FROM users;

-- 2. View all auctions and statuses
-- SELECT id, title, item_name, starting_bid, status, published, start_time, end_time FROM auctions;

-- 3. View all secret bids (Admin / Examiner view only)
-- SELECT b.id, a.title, u.full_name AS bidder, b.amount, b.is_active, b.submitted_at
-- FROM bids b
-- JOIN auctions a ON a.id = b.auction_id
-- JOIN users u ON u.id = b.bidder_id
-- ORDER BY a.id, b.is_active DESC, b.amount DESC, b.submitted_at ASC;

-- 4. View finalized auction results
-- SELECT ar.auction_id, a.title, u.full_name AS winner, ar.winning_amount,
--        ar.total_bidders, ar.total_bids, ar.tie_break_applied, ar.summary_message
-- FROM auction_results ar
-- JOIN auctions a ON a.id = ar.auction_id
-- LEFT JOIN users u ON u.id = ar.winner_id;
