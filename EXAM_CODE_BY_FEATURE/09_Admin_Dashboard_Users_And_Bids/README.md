# 09 — Admin Dashboard, Users & All Bids

- `AdminController.java` — Dashboard KPIs, user/bidder management (enable/disable accounts), view all bids audit log, results, settings, profile.
- `DashboardService.java` & `AdminDashboardStats.java` — Computes all 8 Admin KPI counts.
- `UserService.java` — User search and `toggleUserEnabled(...)` (prevents admin from disabling themselves).
- `AdminBidView.java` — Admin-only bid audit record.
- `dashboard.html`, `users.html`, `bids.html`, `settings.html`, `profile.html` — Admin portal pages.
