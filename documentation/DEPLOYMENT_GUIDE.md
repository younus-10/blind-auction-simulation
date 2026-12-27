# Deployment Guide — BLIND AUCTION SIMULATION

This application is a standard **Java 21 Spring Boot executable JAR** compatible with any cloud hosting platform that supports Java/Docker (such as Render, Railway, AWS Elastic Beanstalk / EC2, Azure App Service, Google Cloud Run, DigitalOcean App Platform, or a college VPS).

> Do **not** deploy Spring Boot as a static Vercel frontend; use a Java/JVM hosting provider with a managed MySQL 8 database.

---

## 1. Build the Production JAR

```powershell
mvn clean package -DskipTests
```

This creates:

```text
target/blind-auction-simulation.jar
```

Run the full test suite before deploying:

```powershell
mvn test
```

---

## 2. Database Setup (MySQL 8.x)

1. Provision a MySQL 8 database named `blind_auction_db`.
2. Execute [`database/schema.sql`](../database/schema.sql) via MySQL Workbench or the MySQL CLI:
   ```bash
   mysql -h <host> -u <user> -p blind_auction_db < database/schema.sql
   ```

---

## 3. Required Production Environment Variables

Activate the `prod` profile (`src/main/resources/application-prod.properties`):

| Variable | Description | Example |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Activates production settings | `prod` |
| `DB_URL` | Managed MySQL JDBC URL | `jdbc:mysql://db.example.com:3306/blind_auction_db?useSSL=true&requireSSL=true&serverTimezone=Asia/Kolkata` |
| `DB_USERNAME` | MySQL user (never commit!) | `auction_app` |
| `DB_PASSWORD` | Strong MySQL password | `(secret)` |
| `PORT` / `SERVER_PORT` | HTTP port assigned by host | `8080` |
| `APP_SEED_ENABLED` | Disable demo seed in production | `false` |
| `JPA_DDL_AUTO` | Schema mode (use `validate` in prod) | `validate` |
| `SCHEDULER_INTERVAL_MS` | Auto-close check interval (ms) | `15000` |
| `APP_UPLOAD_DIR` | Persistent volume path for lot images | `/var/app/uploads` |

---

## 4. Launch Command

```bash
java -Dspring.profiles.active=prod -jar target/blind-auction-simulation.jar
```

---

## 5. Production Security Checklist

- Serve the application strictly over **HTTPS** (`server.servlet.session.cookie.secure=true` is enabled in `application-prod.properties`).
- Keep `APP_SEED_ENABLED=false` in production and create your administrator account with a strong unique password.
- Never commit database credentials or secrets to Git.
- Verify `server.error.include-stacktrace=never` remains active.
- Back up the MySQL database regularly.
