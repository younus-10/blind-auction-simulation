# EXAM CODE BY FEATURE — QUICK STUDY & VIVA GUIDE

> **IMPORTANT:** This folder contains **read-only study copies** of the real working code from `src/main/...`.
> The actual runnable Spring Boot application stays untouched in `src/main/...` so Maven and `java -jar` continue working normally.
> **If you want to edit code**, edit the original files inside `src/main/...` (not these copies).

---

## Which Folder to Open When the Examiner Asks About...

| Examiner Points At | Open This Folder | Key Files Inside |
| :--- | :--- | :--- |
| **Login / Logout / Password Check** | `01_Login_And_Authentication/` | `SecurityConfig.java`, `CustomUserDetailsService.java`, `login.html` |
| **New Bidder Registration** | `02_Bidder_Registration/` | `AuthController.java`, `UserService.java`, `RegisterRequestDto.java`, `register.html` |
| **Homepage / About / Public Auctions** | `03_Public_Pages_And_Home/` | `PublicController.java`, `index.html`, `auctions.html`, `auction-details.html` |
| **Create / Edit / Start / Close Auctions** | `04_Auction_Management_Admin/` | `AdminController.java`, `AuctionService.java`, `Auction.java`, `auction-form.html` |
| **Submit Secret Bid / Multiple Bids / History** | `05_Secret_Bidding_Core/` | `BidController.java`, `BidService.java`, `Bid.java`, `submit-bid.html` |
| **How Bid Privacy & Admin Security Work** | `06_Privacy_And_Role_Protection/` | `SecurityConfig.java`, `PublicAuctionView.java`, `BidderBidView.java`, `SecurityAndPrivacyWebTest.java` |
| **Auto-Close, Winner & Tie-Breaker** | `07_Auto_Close_And_Winner_Selection/` | `AuctionScheduler.java`, `AuctionResultService.java`, `AuctionResult.java` |
| **Bidder Dashboard & Profile** | `08_Bidder_Dashboard_And_Profile/` | `BidderController.java`, `DashboardService.java`, `dashboard.html`, `profile.html` |
| **Admin Dashboard, Users & All Bids** | `09_Admin_Dashboard_Users_And_Bids/` | `AdminController.java`, `AdminDashboardStats.java`, `users.html`, `bids.html` |
| **Database Tables & MySQL Config** | `10_Database_And_Config/` | `schema.sql`, `application.properties`, `DataInitializer.java`, `pom.xml` |
| **Logo (Concept 4), CSS & Dark Theme** | `11_UI_Logo_And_Dark_Theme/` | `styles.css`, `app.js`, `fragments.html`, `logo-mark.svg`, `favicon.svg` |
| **404 / 403 / Validation Errors** | `12_Error_Handling/` | `GlobalExceptionHandler.java`, `CustomErrorController.java`, `404.html`, `403.html` |
| **JUnit 5 / Mockito Tests** | `13_Automated_Tests/` | `BidServiceUnitTest.java`, `AuctionWorkflowIntegrationTest.java`, `SecurityAndPrivacyWebTest.java` |
