# WePick

A microservices-based vehicle relocation platform connecting vehicle owners with drivers for intercity vehicle transportation.

## Architecture

| Service | Port | Database | Implementation |
|---|---:|---|---|
| API Gateway | 8080 | None | M06 |
| User Service | 8081 | wepick_users | M03 (existing) |
| Booking Service | 8082 | wepick_bookings | M04 |
| Driver Service | 8083 | wepick_drivers | M05 |
| Tracking Service | 8084 | wepick_tracking | M07 |

Java 21, Spring Boot 4.2.1, Spring Cloud Gateway, Spring Security, JWT, Spring Data JPA, PostgreSQL, Maven, React, TypeScript, Tailwind and Leaflet. Independent services communicate through REST and WebSocket. Kafka, Redis and production monitoring remain planned.

## Current features

- User registration, login and JWT authentication (M03).
- Customer fare estimation, booking creation, ownership-protected retrieval/history and cancellation.
- Driver profile, simulated verification, availability and deterministic assignment.
- Database-locked driver reservation and durable attempt keys.
- Driver accept/reject and journey lifecycle, with reservation release.
- Unified authenticated API Gateway and private internal routes.
- Simulated GPS ingestion, history and authorized WebSocket broadcasts.
- Customer and driver React dashboards with booking, fare, assignment and journey controls.
- Unit and HTTP/database test sources, frontend tests and real-service smoke script.

## Running locally

Follow [M06–M08 runbook](docs/M06_M08_RUNBOOK.md) to create the tracking database, start the five services and launch the React frontend. The earlier [M04/M05 runbook](docs/M04_M05_RUNBOOK.md) covers booking and driver API contracts. No credentials are included. Java 21, PostgreSQL and Node 22.16+ are required.

## Documentation

- [System design](docs/SYSTEM_DESIGN.md)
- [Booking Service](docs/BOOKING_SERVICE.md)
- [Driver Service](docs/DRIVER_SERVICE.md)
- [Verification report](docs/M04_M05_VERIFICATION.md)
- [Gateway](docs/GATEWAY.md)
- [Tracking Service](docs/TRACKING_SERVICE.md)
- [Frontend](docs/FRONTEND.md)
- [M06–M08 verification](docs/M06_M08_VERIFICATION.md)
- [Progress](docs/PROGRESS.md)
- [Roadmap](docs/MODULES.md)

## Status

- [x] M01 Project initialization
- [x] M02 System design
- [x] M03 User Service
- [x] M04 Booking Service source
- [x] M05 Driver Service source
- [x] M06 API Gateway source
- [x] M07 Tracking Service source
- [x] M08 React Frontend source
- [ ] M09 Scalability
- [ ] M10 Production readiness

Source implementation checkmarks are distinct from deployment status. Verification details and limitations are documented.

Author: Laxman M
