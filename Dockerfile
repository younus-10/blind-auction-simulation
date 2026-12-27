# =====================================================================
# Multi-stage Dockerfile for Blind Auction Simulation (Java 21 + Spring Boot 3.4)
# Works on Render, Railway, Cloud Run, Azure, AWS, or any Docker host.
# =====================================================================

# Stage 1: Build executable JAR with Maven & JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Minimal JRE 21 runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Create non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring \
    && mkdir -p /app/data /app/uploads \
    && chown -R spring:spring /app

COPY --from=build --chown=spring:spring /app/target/blind-auction-simulation.jar app.jar

USER spring

# Default demo profile (override with SPRING_PROFILES_ACTIVE=prod + DB_URL/DB_USERNAME/DB_PASSWORD for MySQL)
ENV SPRING_PROFILES_ACTIVE=local
ENV SPRING_H2_CONSOLE_ENABLED=false
ENV PORT=8080

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Xmx384m -Djava.security.egd=file:/dev/./urandom -Dserver.port=${PORT} -jar /app/app.jar"]
