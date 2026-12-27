# BLIND AUCTION SIMULATION — Complete Academic Project Report

---

## 1. Introduction

**BLIND AUCTION SIMULATION** is a full-stack Java web application designed to model a confidential sealed-bid auction platform. Developed using **Java 21**, **Spring Boot 3.4**, **Spring Security 6**, **Spring Data JPA / Hibernate**, **Thymeleaf**, **Bootstrap 5**, and **MySQL 8.x**, the system enables administrators to schedule and manage auction lots while registered bidders submit private bids whose amounts remain hidden from all other participants until the auction closes.

## 2. Abstract

Traditional open-outcry auctions expose every bid in real time, causing strategic manipulation, sniping, and emotional overbidding. This project implements an academic **sealed-bid (blind) auction** simulation where participants place independent private valuations. Only each bidder's latest valid bid counts as their active bid, while earlier submissions remain securely archived for auditing. A background Spring scheduler automatically transitions auction states based on scheduled timestamps, closes expired auctions without requiring manual admin login, determines the winner using the highest valid active bid with an **earliest-submission tie-breaker rule**, and reveals the winning bidder and winning amount strictly after closing. Privacy guarantees are enforced at the backend DTO and Spring Security layers so losing amounts are never disclosed.

## 3. Problem Statement

Many academic and small-scale auction prototypes either:
1. Expose live bid amounts to all bidders in the browser, violating true blind-auction integrity.
2. Rely solely on frontend hiding instead of backend authorization and DTO separation.
3. Fail to handle multiple bids per bidder, concurrent submissions, or tie-breaking deterministically.
4. Require manual intervention to close auctions after their deadline expires.

There is a need for a secure, transactional, database-backed Java web application that genuinely enforces sealed-bid confidentiality and automated winner determination.

## 4. Objectives

- Build a complete MVC web application in Java 21 and Spring Boot 3.x connected to MySQL.
- Implement secure authentication and role-based access control (`ROLE_ADMIN` and `ROLE_BIDDER`) using BCrypt hashing and CSRF protection.
- Enable administrators to create, edit, publish, start, close, and cancel auctions and audit all users and bids.
- Allow bidders to register, browse auctions, submit multiple secret bids, inspect their private history, and view winning results post-close.
- Guarantee zero leakage of other bidders' bid amounts during active auctions across controllers, DTOs, and HTML source.
- Automate auction start, close, and deterministic winner selection via Spring Scheduling and database locks.
- Deliver clean documentation, automated JUnit 5/Mockito tests, and an examiner-ready codebase.

## 5. Existing System

In conventional manual or open-bid systems:
- Paper sealed-bid envelopes are slow, error-prone, and difficult to audit.
- Open online auction boards expose live highest bids and bidder rankings, encouraging last-second sniping.
- Basic student web projects frequently omit database transactions, pessimistic locking, server-side validation, or automated scheduling.

## 6. Proposed System

The proposed **BLIND AUCTION SIMULATION** provides:
- Digital sealed envelopes stored in MySQL with `DATETIME(6)` microsecond timestamps.
- Strict DTO-based backend separation (`PublicAuctionView`, `BidderBidView`, `PublicResultView`, `AdminBidView`).
- Pessimistic row-level database locking during bid submission and auction closing (`@Lock(LockModeType.PESSIMISTIC_WRITE)`).
- Automated lifecycle management via `AuctionScheduler` running continuously even when no administrator is logged in.
- Distinct geometric brand identity (**Concept 4 — Geometric Auction Mark**) with a refined luxury minimalist UI.

## 7. Software Requirements

- **JDK:** Java 21 LTS (Eclipse Temurin or Oracle JDK)
- **Framework:** Spring Boot 3.4.1 (Web MVC, Security, Data JPA, Validation, Thymeleaf)
- **Build Tool:** Apache Maven 3.9+
- **Database:** MySQL 8.x & MySQL Workbench *(H2 in MySQL compatibility mode supported for tests & local offline demo)*
- **Frontend:** HTML5, CSS3, JavaScript (ES6), Thymeleaf, Bootstrap 5.3, Lucide Icons
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Spring Security MockMvc
- **IDE:** IntelliJ IDEA, Eclipse, or VS Code

## 8. Hardware Requirements

- **Processor:** Dual-core 2.0 GHz or higher
- **RAM:** 4 GB minimum (8 GB recommended)
- **Storage:** 500 MB free disk space for JDK, Maven dependencies, and database files
- **Display:** 1280×720 or higher (responsive layout supports laptop, tablet, and mobile viewports)

## 9. System Architecture

The application follows a classic **Spring Boot Layered MVC Architecture**:

```mermaid
flowchart TD
    U["Browser (Public / Bidder / Admin)"] --> SEC["Spring Security Filter Chain\n(BCrypt, CSRF, RBAC)"]
    SEC --> CTRL["Controllers\n(Public, Auth, Bidder, Bid, Admin)"]
    CTRL --> SVC["Service Layer\n(Business Rules, Validation, @Transactional)"]
    SCHED["AuctionScheduler\n(@Scheduled Lifecycle Job)"] --> SVC
    SVC --> REPO["Spring Data JPA Repositories\n(Pessimistic Write Locking)"]
    REPO --> DB[("MySQL 8.x Database\nusers, auctions, bids, auction_results")]
    SVC --> DTO["Privacy-Safe DTOs\n(PublicAuctionView, BidderBidView, PublicResultView)"]
    DTO --> VIEW["Thymeleaf HTML5 Views\n(+ Bootstrap 5, CSS, JS, Lucide)"]
    VIEW --> U
```

## 10. Use Case Diagram

```mermaid
flowchart LR
    Guest(["Public Visitor"])
    Bidder(["Registered Bidder"])
    Admin(["Administrator"])
    System(["Automated Scheduler"])

    subgraph BAS["BLIND AUCTION SIMULATION"]
        UC1["View Landing & About"]
        UC2["Browse / Search Auctions"]
        UC3["Register & Login"]
        UC4["Submit Multiple Secret Bids"]
        UC5["View Own Active Bid & History"]
        UC6["View Final Results (Post-Close)"]
        UC7["Create / Edit / Publish Auctions"]
        UC8["Start / Close / Cancel Auctions"]
        UC9["Manage Users & Bidders"]
        UC10["Audit All Bids & Results"]
        UC11["Auto-Open / Auto-Close & Pick Winner"]
    end

    Guest --> UC1
    Guest --> UC2
    Guest --> UC3
    Bidder --> UC2
    Bidder --> UC4
    Bidder --> UC5
    Bidder --> UC6
    Admin --> UC7
    Admin --> UC8
    Admin --> UC9
    Admin --> UC10
    System --> UC11
```

## 11. ER Diagram

```mermaid
erDiagram
    USERS ||--o{ AUCTIONS : "creates (created_by_id)"
    USERS ||--o{ BIDS : "submits (bidder_id)"
    AUCTIONS ||--o{ BIDS : "receives (auction_id)"
    AUCTIONS ||--o| AUCTION_RESULTS : "has one (auction_id)"
    USERS ||--o{ AUCTION_RESULTS : "wins (winner_id)"
    BIDS ||--o| AUCTION_RESULTS : "winning bid (winning_bid_id)"

    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR phone
        VARCHAR password
        VARCHAR role
        BOOLEAN enabled
        VARCHAR bio
        DATETIME created_at
        DATETIME updated_at
    }

    AUCTIONS {
        BIGINT id PK
        VARCHAR title
        VARCHAR item_name
        VARCHAR category
        TEXT description
        VARCHAR image_url
        DECIMAL starting_bid
        DATETIME start_time
        DATETIME end_time
        VARCHAR status
        BOOLEAN published
        BIGINT version
        BIGINT created_by_id FK
        DATETIME created_at
        DATETIME updated_at
    }

    BIDS {
        BIGINT id PK
        BIGINT auction_id FK
        BIGINT bidder_id FK
        DECIMAL amount
        BOOLEAN is_active
        VARCHAR note
        DATETIME submitted_at
    }

    AUCTION_RESULTS {
        BIGINT id PK
        BIGINT auction_id UK, FK
        BIGINT winner_id FK
        BIGINT winning_bid_id FK
        DECIMAL winning_amount
        INT total_bids
        INT total_bidders
        BOOLEAN has_winner
        BOOLEAN tie_break_applied
        VARCHAR summary_message
        DATETIME determined_at
    }
```

## 12. Database Design

Defined in [`database/schema.sql`](../database/schema.sql):
- **`users`** — Stores administrator and bidder accounts with `UNIQUE(email)`, `CHECK(role IN ('ROLE_ADMIN', 'ROLE_BIDDER'))`, and BCrypt password hashes.
- **`auctions`** — Stores auction lots, schedules, status constraints (`UPCOMING`, `ACTIVE`, `COMPLETED`, `CANCELLED`), `starting_bid > 0`, `end_time > start_time`, `published`, and `@Version` optimistic lock column.
- **`bids`** — Stores all secret bids with `is_active` flagging the single latest active bid per `(auction_id, bidder_id)` and `DATETIME(6)` precision for deterministic tie-breaking.
- **`auction_results`** — Stores finalized results with `UNIQUE(auction_id)` guaranteeing each auction result can never be generated twice.

## 13. Module Description

1. **Public Portal Module:** Landing page, project overview, searchable/filterable/sortable auction catalogue, and privacy-safe lot detail view.
2. **Authentication & Security Module:** Registration, login, logout, BCrypt encoding, CSRF tokens, session management, and strict RBAC enforcement.
3. **Auction Management Module:** Admin CRUD, image upload validation, draft/publish toggling, manual start/close/cancel controls, and automatic schedule transitions.
4. **Secret Bidding Engine:** Transactional bid submission with pessimistic row locking, multiple bid archiving, and strict bidder-scoped reads.
5. **Automatic Closing & Winner Determination Module:** Periodic `AuctionScheduler` plus idempotent `AuctionResultService` with earliest-submission tie-breaker and no-bid handling.
6. **Bidder Dashboard Module:** KPI summary cards, active bids, complete personal bidding history, participated auctions, won results, and profile management.
7. **Administrator Console Module:** 8 KPI cards, auction monitoring, user/bidder management, full bid audit logs, results ledger, admin profile, and system settings.
8. **Error Handling Module:** Centralized `GlobalExceptionHandler` and `CustomErrorController` rendering branded 404, 403, and generic error views without stack traces.

## 14. Application Workflow

1. **Admin Creates Auction:** Sets title, item, description, image, starting bid, start/end date & time, and publishes.
2. **Auction Activates:** Automatically at `start_time` (via `AuctionScheduler`) or manually by Admin.
3. **Bidders Register & Submit Bids:** Bidders submit one or more sealed bids; each new valid bid deactivates their previous active bid while keeping history intact.
4. **Confidentiality Preserved:** Throughout `ACTIVE` status, HTML pages, DTOs, and controllers withhold all competing bids, rankings, and highest/lowest values.
5. **Auction Closes Automatically:** Once `end_time` passes, `AuctionScheduler` locks the auction row, marks it `COMPLETED`, ranks valid active bids (`amount DESC, submitted_at ASC, id ASC`), applies tie-break if needed, and saves one immutable `AuctionResult`.
6. **Results Revealed:** Winning bidder and winning amount appear on the auction detail page, Bidder Results page, and Admin Results page. Losing bidders' amounts remain hidden from other bidders.

## 15. Testing

Automated tests reside under `src/test/java/com/blindauction/`:
- **`BidServiceUnitTest`** (JUnit 5 + Mockito): verifies active-bid deactivation, admin rejection, zero/negative amount rejection, below-starting-bid rejection, upcoming/expired/cancelled auction rejection.
- **`AuctionWorkflowIntegrationTest`** (`@SpringBootTest`): verifies BCrypt registration & duplicate rejection, auction creation/editing, multiple bids retaining history while only latest active bid counts, earliest-submission tie-breaking, idempotent result creation, no-bid result message, and automatic scheduler transitions.
- **`SecurityAndPrivacyWebTest`** (`MockMvc` + Spring Security Test): verifies public accessibility, role-based login redirects, HTTP 403 restriction when bidders attempt `/admin/**`, CSRF enforcement, valid bid submission, and HTML-level verification that competing secret bid amounts never appear in public or rival bidder HTML responses.

## 16. Results

All core requirements—authentication, authorization, sealed bidding, multi-bid history, DTO privacy, automatic closing, tie-breaking, no-bid handling, admin/bidder dashboards, and custom error views—are implemented and verified through automated tests and live execution checks.

## 17. Conclusion

**BLIND AUCTION SIMULATION** demonstrates how classical Java enterprise technologies (Spring Boot, Spring Security, JPA/Hibernate, Thymeleaf, and MySQL) solve a real-world fairness and privacy problem. Clean package layering, transactional locking, and strict DTO separation make the application reliable, secure, and straightforward to demonstrate during a BTech CSE project examination.

## 18. Future Enhancements

- Email notifications (SMTP) alerting bidders when an auction opens or closes and notifying the winner.
- Multi-currency support and configurable minimum bid increment rules.
- Exportable PDF/CSV audit reports for administrators after auction completion.
- Optional sealed-bid second-price (Vickrey) auction mode alongside the current first-price mode.
- WebSocket countdown synchronization across open browser tabs.
