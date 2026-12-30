# M04/M05 verification report

Date: 30 December 2026.

## Build environment

- Java/JDK 21.0.13.1
- Maven 3.10.2
- Spring Boot 4.2.1
- H2 2.5.252 for isolated HTTP/database tests
- PostgreSQL 17.12 for the real end-to-end smoke test

## Executed results

| Verification | Result |
|---|---|
| Existing User Service Maven packaging (tests skipped) | BUILD SUCCESS |
| Booking Service Maven test | 8 tests passed, 0 failed, 0 errors |
| Driver Service Maven test | 5 tests passed, 0 failed, 0 errors |
| Booking and Driver Service Maven packaging | BUILD SUCCESS |
| Three-service PostgreSQL smoke test | PASS |
| Existing User Service source/config/wrapper comparison | 31 of 31 original non-generated files byte-identical |

The tests were executed against isolated temporary databases, not the user's databases. Existing M03 unit tests were not rerun; the existing User Service was built and exercised in the PostgreSQL smoke test. No live deployment or GitHub changes were performed.

## Automated test coverage (13 tests)

- Booking: exact fares, invalid distance, legal state machine, authentication/role/validation, user ownership/history/cancellation, complete journey, reject/reassign, timeout recovery.
- Driver: profile security/availability, internal secret and idempotent reservation, concurrent reservation, stale release/late reserve prevention, excluded driver matching.

Booking API tests mock DriverClient; both suites run their HTTP servers and actual H2 database. PostgreSQL smoke test separately exercised the genuine REST client, user login tokens and database locks across all three running services.

## Actual PostgreSQL smoke output

```
PASS: all three service health checks
PASS: register/login and verified driver profile
PASS: JWT authentication, role checks, internal endpoint isolation, INR 900 fare
PASS: two concurrent bookings, one reservation; ownership and driver list verified
PASS: legal journey lifecycle, illegal-transition rejection and driver release
PASS: reassignment, rejection, excluded driver, cancellation, idempotent cancellation, history
M04–M05 SMOKE PASSED
```

## Remaining local checks

- Use the original laptop's PostgreSQL credentials and M03 JWT secret.
- Run the Maven tests and import the Postman collection or execute the supplied smoke script against isolated local test databases.
- Review the new files and commit/push from the original Git repository.
- M06, M07 and the frontend remain unimplemented. This is a working backend MVP checkpoint, not a production-ready solution. No real license verification, actual GPS, or performance/load test claims.

See M04_M05_RUNBOOK.md (including limitations) for setup and reproduction.
