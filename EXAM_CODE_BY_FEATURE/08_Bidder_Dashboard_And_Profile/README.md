# 08 — Bidder Dashboard & Profile

- `BidderController.java` — All `/bidder/**` routes strictly scoped to the logged-in `user.getId()`.
- `DashboardService.java` & `BidderDashboardStats.java` — Computes participated auctions, active bids, total bids, winning auctions.
- `UserService.java`, `ProfileUpdateDto.java`, `PasswordChangeDto.java` — Updates profile details and verifies current BCrypt password before changing password.
- `dashboard.html`, `my-auctions.html`, `profile.html` — Bidder UI pages.
