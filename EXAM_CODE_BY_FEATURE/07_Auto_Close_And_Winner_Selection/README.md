# 07 — Auto-Close & Winner Selection

- `BlindAuctionApplication.java` — `@EnableScheduling` turns on background tasks.
- `AuctionScheduler.java` — Runs on startup and every 15s (configurable). Auto-starts due `UPCOMING` auctions and auto-closes expired `ACTIVE` auctions even when no admin is logged in.
- `AuctionResultService.java` — Ranks valid active bids (`amount DESC, submittedAt ASC, id ASC`), applies the earliest-submission tie-breaker, handles zero-bid auctions (`NO WINNER — NO VALID BIDS RECEIVED`), and saves idempotently.
- `AuctionResultRepository.java` & `AuctionResult.java` — `UNIQUE(auction_id)` guarantees a result can never be saved twice.
- `PublicResultView.java` — Only returned when `auction.status == COMPLETED`.
- `my-results.html` & `results.html` — Bidder and Admin result pages.
