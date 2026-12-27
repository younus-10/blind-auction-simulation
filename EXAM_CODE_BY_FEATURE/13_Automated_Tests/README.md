# 13 — Automated Tests

- `BidServiceUnitTest.java` — JUnit 5 + Mockito unit tests (active bid replacement, rejecting admin/zero/negative/below-start/upcoming/expired/cancelled bids).
- `AuctionWorkflowIntegrationTest.java` — Spring Boot integration tests (BCrypt registration, duplicate email rejection, auction CRUD, multi-bid active-only winner rule, tie-breaking, no-bid result, auto-start/auto-close scheduler).
- `SecurityAndPrivacyWebTest.java` — MockMvc tests (public pages, role login redirects, 403 blocking bidder from admin, CSRF enforcement, HTML-level privacy check).
- `application-test.properties` — In-memory H2 config used only during `mvn test`.
