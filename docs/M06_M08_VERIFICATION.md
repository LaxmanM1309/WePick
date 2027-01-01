# M06–M08 verification report — 31 Dec 2026

## Actual validation performed

| Test | Result | Notes |
|---|---|---|
| New gateway Java production + test source compilation | PASS | ECJ Java 21 against Spring Boot 4.2.1, Spring Framework 7.1.1, Spring Cloud Gateway 5.1.1 and JJWT 0.12.6 dependency jars. |
| New tracking Java production + test source compilation | PASS | ECJ Java 21 against Spring Security 7.2.1, Spring Data JPA 4.2.1 and relevant dependency jars. |
| Standalone JUnit targeted tests | 3 passed, 0 failed | JWT valid/invalid issuer, role, expiry, signature and missing header; interpolation endpoints; simulated persistence, duplicate prevention and delivery stop, using fake repository/booking client. |
| React/Vite production build | PASS | npm ci/install, tsc and vite build. |
| TypeScript helper tests | 2 passed, 0 failed | Lifecycle actions, coordinate validation and display. |
| Playwright browser workflow with mocked gateway | PASS | Customer login, fare ₹900, booking; driver login/profile/availability, acceptance, pickup/transit, demo GPS, mocked WebSocket subscribed/live update, delivered; mobile width without horizontal overflow. Tests use stubbed HTTP and WS only. |
| OpenStreetMap remote tiles in sandbox | NOT VERIFIED | Leaflet overlay and sample coordinate markers rendered; sandbox network did not supply base tiles. UI reports tile failure. |
| Gateway Spring Boot HTTP integration test | NOT RUN | Source compiled; Maven dependency resolution was too slow in this environment, and the available Java installation had no javac. |
| Tracking Spring Boot/H2 HTTP integration test | NOT RUN | Source compiled; same Maven limitation. |
| Real gateway + five-service PostgreSQL + WebSocket smoke | NOT RUN | Requires live local services and isolated PostgreSQL databases. Run infrastructure/scripts/smoke_m06_m08.py. |

Source checkmarks in PROGRESS.md mark implementation, not a verified deployment. Manual compilation and targeted unit tests are not equivalent to running the full Maven suites. No GitHub push, real service deployment, payment, real verification, real GPS or route accuracy claim.

## Commands for local completion

Follow M06_M08_RUNBOOK.md; from each new backend service run .\mvnw.cmd test, then start all five and run the real smoke test. Start frontend and run a customer/driver journey in separate tabs.

## Development decisions and known limits

- Static route discovery, shared HMAC JWT and a separate internal REST secret are retained from M01–M05. Public ingress strips untrusted internal credentials. Downstream service ports must remain private in deployment.
- Explicit authenticated driver start/stop replaces the planned internal tracking start/stop endpoints; avoids changes to the booking service and validates status on each simulation step.
- Simulations and WebSocket connections are in memory on a single tracking instance, and timed broadcasting may skip intermediate samples (history retains them). The tracking service stops simulation if its authorization check or persistence fails. No multi-node coordination or retry reconciliation.
- Map route is a polyline of observed coordinates. No real road route calculation; distance is user input. The base tile server requires an internet connection. No actual smartphone GPS.
- M09 and M10 not implemented; Docker, Redis, Kafka, production hardening, deployment and performance benchmarks are future work.
