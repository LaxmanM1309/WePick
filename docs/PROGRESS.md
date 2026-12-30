# WePick — Development Progress

## Current checkpoint

- M01 — Project Initialization: complete (user confirmed)
- M02 — System Design: complete (user confirmed)
- M03 — User Service: complete (user confirmed; existing source preserved)
- M04 — Booking Service: implementation delivered; see verification report.
- M05 — Driver Service: implementation delivered; see verification report.
- Next: M06.01 — API Gateway initialization, after local verification and Git commit.

## M04 implementation checklist

- [x] M04.01 Spring Boot service initialization
- [x] M04.02 Booking database and entities
- [x] M04.03 Booking status enumeration
- [x] M04.04 Booking DTOs and repository
- [x] M04.05 Fare estimation logic
- [x] M04.06 Create booking API
- [x] M04.07 Retrieval and paginated history
- [x] M04.08 Valid booking status transitions
- [x] M04.09 Cancellation
- [x] M04.10 Automated test sources and documentation

## M05 implementation checklist

- [x] M05.01 Service initialization
- [x] M05.02 Driver profile and database
- [x] M05.03 Driver availability management
- [x] M05.04 Simulated verification status
- [x] M05.05 Deterministic matching logic
- [x] M05.06 Booking assignment via REST
- [x] M05.07 Accept and reject
- [x] M05.08 Duplicate reservation prevention
- [x] M05.09 Journey start and completion
- [x] M05.10 Automated test sources and documentation

These checkmarks mean the source implementation exists. Local environment setup, verification and GitHub push are the user's next tasks; see docs/M04_M05_VERIFICATION.md for tests actually performed.

## Environment

Java 21, Spring Boot 4.2.1, Maven, PostgreSQL. Monorepo with one independent DB per service. User 8081 (wepick_users), Booking 8082 (wepick_bookings), Driver 8083 (wepick_drivers). Future Gateway 8080, Tracking 8084.

## Documentation

- BOOKING_SERVICE.md
- DRIVER_SERVICE.md
- M04_M05_RUNBOOK.md
- M04_M05_VERIFICATION.md
- SYSTEM_DESIGN.md

## Known technical debt

Hibernate ddl-auto=update is development-only. Real driver verification, address/route distance verification, outbox/reconciliation, reservation expiry, asymmetric JWT, TLS and production migrations are future work. M06 gateway, M07 Tracking, M08 frontend, M09 scalability and M10 production readiness remain pending.

Repository: https://github.com/LaxmanM1309/WePick
Git push: pending user review and verification. No remote changes performed.
