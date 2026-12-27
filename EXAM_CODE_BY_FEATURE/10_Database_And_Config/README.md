# 10 — Database & Configuration

- `schema.sql` — Complete MySQL 8 schema (`users`, `auctions`, `bids`, `auction_results`) with foreign keys, unique constraints, CHECK constraints, and indexes.
- `sample-data.sql` — Ready-to-run MySQL Workbench inspection queries.
- `application.properties` — Primary MySQL config, UTF-8 encoding, `\u20B9` rupee symbol.
- `application-local.properties` — Offline H2 database (`MODE=MySQL`) profile used when MySQL isn't installed.
- `application-prod.properties` — Production environment-variable config.
- `DataInitializer.java` — Seeds demo admin, bidders, and 7 sample auctions on first startup.
- `WebConfig.java` — Serves uploaded auction images from `/uploads/**`.
- `pom.xml` — All Maven dependencies (Java 21, Spring Boot 3.4.1, Security, JPA, Thymeleaf, MySQL, H2, JUnit 5).
