# BLIND AUCTION SIMULATION

**BTech Computer Science Engineering — Complete Java Full-Stack Web Application**

A sealed-bid (blind) auction simulation web application built with **Java 21**, **Spring Boot 3.4**, **Spring MVC**, **Spring Security 6**, **Spring Data JPA / Hibernate**, **Thymeleaf**, **Bootstrap 5**, **Lucide Icons**, and **MySQL 8.x**.

> **Brand Identity:** Concept 4 — *Geometric Auction Mark* inspired by the letter **B**, styled in Deep Forest Green (`#172B25`), Muted Green (`#315B48`), Warm Cream (`#E5E1D5`), White (`#FFFFFF`), and subtle Soft Gold (`#C6A45C`).

---

## Key Features

- **Sealed-Bid Confidentiality:** During active auctions, bidders can never view competing bid amounts, highest/lowest offers, live rankings, or rival bid histories — enforced at the server & DTO layer.
- **Multiple Bids & Active Bid Rule:** Bidders may submit multiple secret bids in the same auction. Only the latest valid bid remains `active = true`; earlier bids stay preserved as historical records.
- **Automatic Auction Closing & Winner Determination:** Spring Scheduling automatically starts upcoming auctions, closes expired auctions even when no admin is logged in, and saves finalized results idempotently.
- **Deterministic Tie-Breaking:** Highest active valid bid wins. If multiple bidders share the exact highest amount, the earliest-submitted bid wins (microsecond precision timestamps).
- **No-Bid Handling:** Displays `NO WINNER — NO VALID BIDS RECEIVED` when an auction closes with zero valid bids.
- **Role-Based Access Control (Spring Security):** BCrypt password hashing (strength 12), CSRF protection, session fixation protection, and strict separation between `ROLE_ADMIN` and `ROLE_BIDDER`.
- **Full Public, Bidder & Admin Portals:** 25+ connected Thymeleaf views with custom 404/403/error pages.

---

## Demo Accounts (Seeded Automatically When Empty)

| Role | Email | Password |
| :--- | :--- | :--- |
| Administrator | `admin@blindauction.edu` | `Admin@123` |
| Bidder 1 | `ananya@example.com` | `Bidder@123` |
| Bidder 2 | `rohan@example.com` | `Bidder@123` |
| Bidder 3 | `priya@example.com` | `Bidder@123` |

*(Demo seeding is controlled by `app.seed.enabled=true` and disabled automatically in the `prod` profile.)*

---

## Quick Start — Running Locally

### Option 1: With MySQL 8.x & MySQL Workbench (Primary)

1. Open **MySQL Workbench** and execute [`database/schema.sql`](database/schema.sql).
2. Configure environment variables (or edit `src/main/resources/application.properties`):
   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/blind_auction_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   ```
3. Run the application using Maven:
   ```powershell
   mvn spring-boot:run
   ```
4. Open `http://localhost:8080`.

*(Optionally inspect seeded tables with the reference queries in [`database/sample-data.sql`](database/sample-data.sql).)*

### Option 2: Quick Offline / Local Demo Profile (H2 in MySQL Compatibility Mode)

If MySQL Server is not installed on the demo laptop, run with the `local` profile:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

This stores data persistently in `./data/blind_auction_local` using H2 in `MODE=MySQL`.

---

## Running Automated Tests

```powershell
mvn test
```

Runs JUnit 5, Mockito unit tests, Spring Boot integration tests, and Spring Security MockMvc privacy tests:
- `BidServiceUnitTest`
- `AuctionWorkflowIntegrationTest`
- `SecurityAndPrivacyWebTest`

---

## Project Structure

```text
src/main/java/com/blindauction/
├── BlindAuctionApplication.java
├── config/          (WebConfig, DataInitializer)
├── controller/      (PublicController, AuthController, BidderController, BidController, AdminController, CustomErrorController, GlobalModelAdvice)
├── dto/             (Forms & privacy-safe view records)
├── entity/          (User, Auction, Bid, AuctionResult, Role, AuctionStatus)
├── exception/       (BusinessException, ResourceNotFoundException, GlobalExceptionHandler)
├── repository/      (Spring Data JPA repositories with pessimistic write locks)
├── security/        (SecurityConfig, CustomUserDetails, CustomUserDetailsService)
├── service/         (UserService, AuctionService, BidService, AuctionResultService, AuctionScheduler, DashboardService)
└── validation/      (ValidAuctionWindow, AuctionWindowValidator, ValidPasswordMatch, PasswordMatchValidator)

src/main/resources/
├── application.properties       (MySQL primary)
├── application-local.properties (H2 MySQL-compat local demo)
├── application-prod.properties  (Environment-driven production config)
├── static/css/styles.css
├── static/js/app.js
├── static/images/logo-mark.svg & lot-*.svg
└── templates/ (common, public, auth, bidder, admin, error)

database/
├── schema.sql
└── sample-data.sql

documentation/
├── PROJECT_REPORT.md
├── FEATURE_TO_CODE_MAPPING.md
└── DEPLOYMENT_GUIDE.md
```

---

## Documentation for Examination

- Full 18-Section Academic Report (with Use Case & ER Diagrams): [`documentation/PROJECT_REPORT.md`](documentation/PROJECT_REPORT.md)
- Complete Feature-to-Code Mapping & Viva Guide: [`documentation/FEATURE_TO_CODE_MAPPING.md`](documentation/FEATURE_TO_CODE_MAPPING.md)
- Production Build & Cloud Deployment Guide: [`documentation/DEPLOYMENT_GUIDE.md`](documentation/DEPLOYMENT_GUIDE.md)
