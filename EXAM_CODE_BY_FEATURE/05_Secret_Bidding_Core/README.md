# 05 — Secret Bidding Core (Most Important!)

- `BidController.java` — Handles `GET/POST /bidder/auctions/{auctionId}/bid`.
- `BidService.java` — The heart of the project! Validates bidder role, active window, and amount (`> 0` and `>= startingBid`), acquires a pessimistic DB write lock on the auction, marks earlier bids by this bidder as `active = false`, and saves the new bid as `active = true`.
- `BidRepository.java` — `deactivatePreviousBids(...)`, bidder-scoped queries, and winner-ranking query (`amount DESC, submittedAt ASC, id ASC`).
- `Bid.java` — `bids` table entity with `is_active` and `submitted_at` timestamp.
- `BidFormDto.java` & `BidderBidView.java` — Form validation and privacy-safe DTO.
- `submit-bid.html`, `my-active-bids.html`, `my-history.html` — Bidder bidding pages.

**Viva line:** *"A bidder can submit multiple bids. Previous bids stay in the database as historical records (`is_active = false`), and only the latest valid bid (`is_active = true`) counts when picking the winner."*
