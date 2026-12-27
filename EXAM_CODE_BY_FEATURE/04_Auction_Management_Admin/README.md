# 04 — Auction Management (Admin)

- `AdminController.java` — Routes for `/admin/auctions`, `/new`, `/{id}/edit`, `/{id}/publish`, `/{id}/start`, `/{id}/close`, `/{id}/cancel`.
- `AuctionService.java` — Business logic for CRUD, safe image uploads (`uploads/`), status validation, and lifecycle actions.
- `AuctionRepository.java` — JPA queries including `findByIdForUpdate(...)` (pessimistic write lock) and `searchAuctions(...)`.
- `Auction.java` & `AuctionStatus.java` — `auctions` entity (`@Version` optimistic locking) and enum (`UPCOMING`, `ACTIVE`, `COMPLETED`, `CANCELLED`).
- `AuctionFormDto.java` — Separates start/end date & time fields.
- `ValidAuctionWindow.java` & `AuctionWindowValidator.java` — Ensures `endTime` is strictly after `startTime`.
- `auctions.html`, `auction-form.html`, `auction-details.html` — Admin management UI.
