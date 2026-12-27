# 03 — Public Pages & Home

- `PublicController.java` — Handles `/`, `/about`, `/auctions`, `/auctions/{id}`, `/dashboard`, and `/access-denied`.
- `GlobalModelAdvice.java` — Supplies app name, currency symbol (`\u20B9` = ₹), and logged-in user metadata to every template.
- `index.html` — Landing page (hero, how blind auctions work, featured lots, features, CTA).
- `about.html` — Academic project overview & rules.
- `auctions.html` — Public auction catalogue with search, filter, and sort.
- `auction-details.html` — Shows lot details; hides other bids while active; reveals ONLY the winner after completion.
- `fragments.html` — Shared navbar, footer, Geometric Auction Mark logo, dark theme toggle, status badges, and auction cards.
