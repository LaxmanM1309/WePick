# WePick

A microservices-based vehicle relocation platform connecting vehicle owners with drivers for intercity vehicle transportation.

## Architecture

| Service | Port | Database | Implementation |
|---|---:|---|---|
| API Gateway | 8080 | None | Planned (M06) |
| User Service | 8081 | wepick_users | M03 (existing) |
| Booking Service | 8082 | wepick_bookings | M04 |
| Driver Service | 8083 | wepick_drivers | M05 |
| Tracking Service | 8084 | wepick_tracking | Planned (M07) |

Java 21, Spring Boot 4.2.1, Spring Security, JWT, Spring Web MVC, Spring Data JPA, PostgreSQL and Maven. Independent services communicate through REST. React, WebSocket, Kafka, Redis and production monitoring are planned.

## Current features

- User registration, login and JWT authentication (M03).
- Customer fare estimation, booking creation, ownership-protected retrieval/history and cancellation.
- Driver profile, simulated verification, availability and deterministic assignment.
- Database-locked driver reservation and durable attempt keys.
- Driver accept/reject and journey lifecycle, with reservation release.
- Unit and HTTP/database integration test sources and an end-to-end smoke script.

## Running locally

Follow [M04/M05 runbook](docs/M04_M05_RUNBOOK.md) for SQL, environment variables, launching all three services, tests and Postman. User Service source remains as supplied. No credentials are included. A Java 21 JDK and PostgreSQL are required.

## Documentation

- [System design](docs/SYSTEM_DESIGN.md)
- [Booking Service](docs/BOOKING_SERVICE.md)
- [Driver Service](docs/DRIVER_SERVICE.md)
- [Verification report](docs/M04_M05_VERIFICATION.md)
- [Progress](docs/PROGRESS.md)
- [Roadmap](docs/MODULES.md)

## Status

- [x] M01 Project initialization
- [x] M02 System design
- [x] M03 User Service
- [x] M04 Booking Service source
- [x] M05 Driver Service source
- [ ] M06 API Gateway
- [ ] M07 Tracking Service
- [ ] M08 React Frontend
- [ ] M09 Scalability
- [ ] M10 Production readiness

Source implementation checkmarks are distinct from deployment status. Verification details and limitations are documented.

Author: Laxman M
