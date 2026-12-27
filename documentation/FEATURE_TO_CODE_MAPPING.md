# Feature-to-Code Mapping & Examination Study Guide

This document maps every major feature of **BLIND AUCTION SIMULATION** directly to the exact Java files and HTML templates implemented in this workspace.

---

## 1. Feature-to-Code Mapping

| Feature | Controller | Service | Repository | Entity | Frontend Template(s) | How It Works |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Landing Page & About** | `PublicController.java` | `AuctionService.java` | `AuctionRepository.java` | `Auction.java` | `public/index.html`, `public/about.html` | Loads featured public auctions and live counts by status without exposing any private bid data. |
| **Browse / Filter / Sort Auctions** | `PublicController.java`, `BidderController.java` | `AuctionService.java` | `AuctionRepository.java` | `Auction.java` | `public/auctions.html`, `bidder/auctions.html` | Applies keyword, status, category, and sort parameters via JPQL `searchAuctions(...)` and returns privacy-safe `PublicAuctionView` records. |
| **Auction Details (Privacy-Safe)** | `PublicController.java`, `BidderController.java` | `AuctionService.java`, `BidService.java`, `AuctionResultService.java` | `AuctionRepository.java`, `BidRepository.java`, `AuctionResultRepository.java` | `Auction.java`, `Bid.java`, `AuctionResult.java` | `public/auction-details.html`, `bidder/auction-details.html` | Shows schedule and starting bid. If bidder is logged in, loads ONLY their own active bid and history. Reveals result ONLY when `status == COMPLETED`. |
| **Bidder Registration** | `AuthController.java` | `UserService.java` | `UserRepository.java` | `User.java`, `Role.java` | `auth/register.html` | Validates fields (`RegisterRequestDto` + `@ValidPasswordMatch`), checks duplicate email, hashes password with BCrypt (strength 12), assigns `ROLE_BIDDER`, and saves to `users`. |
| **Login / Logout / Role Redirect** | `AuthController.java`, `PublicController.java` | `CustomUserDetailsService.java` | `UserRepository.java` | `User.java` | `auth/login.html` | Spring Security authenticates via BCrypt, creates session, redirects `ROLE_ADMIN` to `/admin/dashboard` and `ROLE_BIDDER` to `/bidder/dashboard`, enforces CSRF on POST `/logout`. |
| **Create / Edit Auction** | `AdminController.java` | `AuctionService.java` | `AuctionRepository.java` | `Auction.java` | `admin/auction-form.html` | Validates `AuctionFormDto` (including `@ValidAuctionWindow`), handles optional image upload safely, and saves schedule/pricing/status to `auctions`. |
| **Publish / Start / Close / Cancel Auction** | `AdminController.java` | `AuctionService.java`, `AuctionResultService.java` | `AuctionRepository.java`, `AuctionResultRepository.java` | `Auction.java`, `AuctionResult.java` | `admin/auction-details.html`, `admin/auctions.html` | Locks auction row pessimistically, validates allowed state transitions, and calls `finalizeAuctionResult(...)` on close. |
| **Submit Secret Bid (Multiple Bids)** | `BidController.java` | `BidService.java` | `BidRepository.java`, `AuctionRepository.java`, `UserRepository.java` | `Bid.java`, `Auction.java`, `User.java` | `bidder/submit-bid.html` | Validates bidder role, active window, and amount (`> 0` and `>= startingBid`), acquires pessimistic lock on auction, marks prior bids `active = false`, and saves new bid with `active = true`. |
| **My Active Bids & My Bidding History** | `BidderController.java` | `BidService.java` | `BidRepository.java` | `Bid.java` | `bidder/my-active-bids.html`, `bidder/my-history.html` | Queries strictly scoped by authenticated `bidderId`, mapping results to `BidderBidView`. |
| **My Auctions & My Results** | `BidderController.java` | `AuctionService.java`, `AuctionResultService.java` | `AuctionRepository.java`, `AuctionResultRepository.java` | `Auction.java`, `AuctionResult.java` | `bidder/my-auctions.html`, `bidder/my-results.html` | Lists participated auctions and finalized winning/participated results without losing bidders' amounts. |
| **Automatic Auction Closing & Tie-Breaker** | *(Background Task)* | `AuctionScheduler.java`, `AuctionResultService.java` | `AuctionRepository.java`, `BidRepository.java`, `AuctionResultRepository.java` | `Auction.java`, `Bid.java`, `AuctionResult.java` | Visible on all auction detail & results views | Runs on startup and every 15s (configurable). Starts due upcoming lots, closes expired lots, ranks valid active bids by `amount DESC, submitted_at ASC, id ASC`, and saves one result (or `NO WINNER — NO VALID BIDS RECEIVED`). |
| **Admin Dashboard KPIs** | `AdminController.java` | `DashboardService.java` | All 4 repositories | All 4 entities | `admin/dashboard.html` | Aggregates total users, bidders, auctions by status, total bids, total winners, recent auctions, registrations, and recent bids. |
| **Manage Users & Bidders** | `AdminController.java` | `UserService.java` | `UserRepository.java` | `User.java` | `admin/users.html` | Searches users/bidders by keyword/role and lets admin enable or disable accounts (cannot self-disable). |
| **View All Bids (Admin Audit)** | `AdminController.java` | `BidService.java` | `BidRepository.java` | `Bid.java` | `admin/bids.html` | Strictly restricted to `ROLE_ADMIN`; maps full bid records to `AdminBidView` with auction and active-only filters. |
| **Profile & Password Update** | `BidderController.java`, `AdminController.java` | `UserService.java` | `UserRepository.java` | `User.java` | `bidder/profile.html`, `admin/profile.html` | Updates name/phone/bio or verifies current BCrypt password before hashing and saving a new password. |
| **Error Handling (404 / 403 / 500)** | `CustomErrorController.java` | — | — | — | `error/404.html`, `error/403.html`, `error/error.html` | `GlobalExceptionHandler.java` catches domain/database/upload exceptions and renders clean user-friendly pages. |

---

## 2. Top Java Files to Study for Your College Examination

If your examiner asks you to walk through the code, open these 6 files in order:

1. **`entity/Bid.java`** — Explains the core data model: `isActive` flag separating the latest valid bid from archived history, and `submittedAt` timestamp used for tie-breaking.
2. **`entity/AuctionResult.java`** — Explains why `unique = true` on `auction_id` prevents duplicate winners and stores `NO_WINNER_MESSAGE`.
3. **`security/SecurityConfig.java`** — Explains BCrypt password encoding, CSRF protection, `/admin/**` vs `/bidder/**` URL protection, and role-based login redirect.
4. **`service/BidService.java`** — Explains server-side validation, pessimistic row locking (`findByIdForUpdate`), multiple-bid handling (`deactivatePreviousBids`), and bidder-scoped privacy reads.
5. **`service/AuctionResultService.java`** — Explains the winner selection query (`amount DESC, submittedAt ASC, id ASC`), tie-break detection, and idempotency.
6. **`service/AuctionScheduler.java`** — Explains how `@Scheduled` automatically opens and closes auctions even when no administrator is logged in.

---

## 3. Common Viva Questions & Short Answers

- **Q: How do you guarantee a bidder cannot see another bidder's bid by inspecting HTML or DevTools?**
  *A:* Public and bidder controllers never load rival `Bid` objects or pass `Auction.bids` to templates. They only pass privacy-safe Java records (`PublicAuctionView`, `BidderBidView`, `PublicResultView`) scoped to the authenticated `user.getId()`.
- **Q: What happens if a bidder submits ₹5,000 first and then ₹4,000 later?**
  *A:* The business rule states the *latest valid bid* becomes the active bid. In `BidService.submitBid()`, the ₹5,000 bid is marked `active = false` (kept as history) and ₹4,000 becomes `active = true`. Only ₹4,000 participates in winner determination.
- **Q: What if two bidders submit the exact same highest active amount?**
  *A:* `BidRepository.findValidActiveBidsRanked(...)` sorts by `amount DESC, submittedAt ASC, id ASC`. The earlier submission wins deterministically and `tieBreakApplied` is set to `true`.
- **Q: What prevents two simultaneous bids from both staying active?**
  *A:* `AuctionRepository.findByIdForUpdate(auctionId)` acquires a database pessimistic write lock (`SELECT ... FOR UPDATE`) inside a `@Transactional` method, serializing concurrent submissions on the same auction.
- **Q: Why does a blind auction result stay hidden during the auction?**
  *A:* `AuctionResultService.getPublicResultIfCompleted(...)` explicitly checks `auction.getStatus() == AuctionStatus.COMPLETED` before returning a result DTO.
