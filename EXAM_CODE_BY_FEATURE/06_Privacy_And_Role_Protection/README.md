# 06 — Privacy & Role Protection

- `SecurityConfig.java` — Blocks `/admin/**` for bidders (`hasRole("ADMIN")`), blocks `/bidder/**` for admins, enables CSRF protection.
- `PublicAuctionView.java` — DTO for public/bidder auction cards/details: contains ZERO bid amounts or rival names.
- `BidderBidView.java` — DTO containing ONLY the logged-in bidder's own bid.
- `PublicResultView.java` — Post-close result DTO: reveals ONLY winner name and winning amount, NEVER losing amounts.
- `AdminBidView.java` — Admin-only DTO for auditing all bids.
- `403.html` — Custom access-denied page shown when a bidder hits an admin URL.
- `SecurityAndPrivacyWebTest.java` — Automated proof that HTML responses never leak rival secret bids.

**Viva line:** *"Privacy is enforced on the Java backend using separate DTOs and Spring Security — not just by hiding buttons in HTML."*
