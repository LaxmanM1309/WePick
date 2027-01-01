# WePick — Development Progress

## Current checkpoint

- M01 — Project Initialization: complete (user confirmed)
- M02 — System Design: complete (user confirmed)
- M03 — User Service: complete (user confirmed; existing source preserved)
- M04 — Booking Service: implementation delivered; see verification report.
- M05 — Driver Service: implementation delivered; see verification report.
- M06 — API Gateway: source implemented.
- M07 — Tracking Service: source implemented.
- M08 — React frontend: source implemented.
- Next: Verify all five services locally, complete smoke test, review & commit; then M09.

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

Java 21, Spring Boot 4.2.1, Maven, PostgreSQL. Monorepo with one independent DB per service. User 8081 (wepick_users), Booking 8082 (wepick_bookings), Driver 8083 (wepick_drivers). Gateway 8080, Tracking 8084 (wepick_tracking), frontend 5173.

## Documentation

- BOOKING_SERVICE.md
- DRIVER_SERVICE.md
- M04_M05_RUNBOOK.md
- M04_M05_VERIFICATION.md
- SYSTEM_DESIGN.md

## Known technical debt

Hibernate ddl-auto=update is development-only. Real driver verification, address/route distance verification, outbox/reconciliation, reservation expiry, asymmetric JWT, TLS and production migrations are future work. Straight-line simulation, polling-based WebSocket distribution, single-instance in-memory simulation, Redis/Kafka (M09) and production readiness (M10) remain limitations or future work.

Repository: https://github.com/LaxmanM1309/WePick
Git push: pending user review and verification. No remote changes performed.

## M06–M08 implementation checklist

### M06 — API Gateway and Service Communication


- [x] M06.01 — Spring Cloud Gateway initialization
- [x] M06.02 — Route configuration
- [x] M06.03 — JWT validation and security
- [x] M06.04 — REST-based inter-service communication
- [x] M06.05 — Timeout and error handling
- [x] M06.06 — Service discovery evaluation
- [x] M06.07 — CORS configuration
- [x] M06.08 — End-to-end backend testing (test source only for testing steps; see verification report)


### M07 — Tracking Service


- [x] M07.01 — Service initialization
- [x] M07.02 — GPS location data model
- [x] M07.03 — Location ingestion REST API
- [x] M07.04 — Simulated GPS generator
- [x] M07.05 — Location history
- [x] M07.06 — WebSocket configuration
- [x] M07.07 — Real-time location broadcasting
- [x] M07.08 — Map and routing integration
- [x] M07.09 — Tracking authorization
- [x] M07.10 — Testing and documentation (test source only for testing steps; see verification report)


### M08 — React Frontend


- [x] M08.01 — React and TypeScript initialization
- [x] M08.02 — Tailwind CSS and design system
- [x] M08.03 — Landing page
- [x] M08.04 — Registration and login
- [x] M08.05 — Authentication state management
- [x] M08.06 — Customer dashboard
- [x] M08.07 — Booking and fare estimation UI
- [x] M08.08 — Driver dashboard
- [x] M08.09 — Booking status and history
- [x] M08.10 — Real-time tracking map
- [x] M08.11 — API integration and error handling
- [x] M08.12 — End-to-end MVP testing (test source only for testing steps; see verification report)


These source checkmarks do not imply live deployment or that every test passed. See M06_M08_VERIFICATION.md for actual results.
