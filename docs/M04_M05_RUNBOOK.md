# WePick — M04 and M05 setup and verification (Windows / IntelliJ)

## 1. Copy safely

Extract the ZIP to a temporary folder. Copy the two new service folders, updated docs, README and infrastructure additions into your existing We Pick Git repository. Do not replace your local .git folder. No .git, target, .idea, .iml, or actual environment secrets are included in the delivery.

## 2. PostgreSQL

Keep your existing M03 database and role. In pgAdmin, connect as postgres to database postgres and execute these individually:

    CREATE DATABASE wepick_bookings OWNER wepick_user;
    CREATE DATABASE wepick_drivers OWNER wepick_user;

Skip if they already exist. This script is available at infrastructure/postgres/m04-m05.sql. Hibernate ddl-auto=update is retained for local development; do not use it as production migrations.

## 3. Configuration

All three services must receive the same DB_PASSWORD (for the existing DB role) and JWT_SECRET (the same Base64 HS256 key used by M03). Both new services must receive the same independent WEPICK_INTERNAL_SECRET (minimum 32 characters). Never commit actual credentials.

Set the JWT secret to your existing value, not a new value unless you want to invalidate older tokens. For the internal secret you can generate a fresh Base64 value:

    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    $env:WEPICK_INTERNAL_SECRET = [Convert]::ToBase64String($bytes)

Set the current terminal variables:

    $env:DB_PASSWORD = "<your existing PostgreSQL password>"
    $env:JWT_SECRET = "<your existing M03 Base64 JWT secret>"

Set variables in IntelliJ Run Configuration -> Environment variables, or set the same values in each terminal where you launch a service. The values above are placeholders. DB_USERNAME defaults to wepick_user for both new services. JWT_ISSUER defaults to wepick-user-service. DRIVER_SERVICE_URL defaults to http://localhost:8083.

DRIVER_DEMO_AUTO_VERIFY=true is a deliberate demo-only default. Set false outside the demo (there is no admin verification endpoint yet). DRIVER_ASSIGNMENT_ENABLED=false lets you exercise M04 independently of M05; when enabled, bookings automatically attempt matching.

## 4. Start services in three terminals

From the existing repository:

    cd backend\user-service
    .\mvnw.cmd spring-boot:run

    cd backend\driver-service
    .\mvnw.cmd spring-boot:run

    cd backend\booking-service
    .\mvnw.cmd spring-boot:run

For each terminal, configure the environment variables first. Java 21 full JDK is required, not only a JRE. Import each service pom.xml into IntelliJ as a Maven project.

Health: http://localhost:8081/actuator/health, http://localhost:8082/actuator/health, http://localhost:8083/actuator/health. Expect {"status":"UP"}.

## 5. Automated tests

From each new service directory: .\mvnw.cmd test.
The two service suites use H2 in PostgreSQL mode with synthetic test-only credentials. No local PostgreSQL instance is required for those tests. For the real three-service smoke test, launch PostgreSQL plus all three services, then from the repository root run:

    python infrastructure\scripts\smoke_m04_m05.py

Run only against a fresh or isolated local test database because the matcher may assign another previously available driver; this script writes demo records. It registers new unique customer and driver accounts, verifies authorization, fare estimation, profile, matching, no double assignment, journey completion, rejection, reassignment and cancellation. It prints each PASS and exits nonzero on failure.

## 6. Postman workflow

Import infrastructure/postman/WePick_M04_M05.postman_collection.json. In the collection Variables, base URLs point at localhost. Change demo password and run suffix if desired. Execute in order; registration requests use generated test suffixes, login requests save tokens and creation saves booking_id. The flow expects no unrelated available driver profiles. If a test fails, inspect the response before continuing.

1. Register a CUSTOMER and DRIVER using User Service.
2. Login both, save customer_token and driver_token.
3. Driver creates profile with licenseNumber, then chooses AVAILABLE.
4. Customer estimates CAR 50 km: 900.00 INR.
5. Customer creates a booking, expecting DRIVER_ASSIGNED if an eligible driver exists.
6. Customer lists history, driver lists assigned, then driver accepts.
7. Driver sets PICKED_UP -> IN_TRANSIT -> DELIVERED.
8. Driver profile now AVAILABLE.
9. New request: cancel before pickup, verify driver released.
10. Run the smoke script for broader behavior.

## 7. Expected state transitions

    Booking: PENDING -> DRIVER_ASSIGNED -> ACCEPTED -> PICKED_UP -> IN_TRANSIT -> DELIVERED
    Driver:  OFFLINE -> AVAILABLE -> RESERVED -> BUSY ----------------------------> AVAILABLE

If no driver exists, booking remains PENDING. When a driver becomes available, customer calls POST /api/bookings/{id}/assign. Reject returns booking to PENDING and excludes the last rejecting driver. If a driver service call fails after an attempt started, retry assignment or cancellation when it is healthy. Repeated accept/reject/cancel and step retries are only idempotent within the corresponding workflow state.

## 8. Security notes

Never add a caller-supplied customerId or driverId to public requests. New services validate the issuer, expiry, signature and role independently. Keep /internal/** private; never publish it through M06. Shared HMAC signing and internal secret over local HTTP are MVP choices; use TLS, private networks, secret rotation and asymmetric user-token verification for deployment. Auth claims are trusted until expiry (user revocation/role-change propagation is not included).

## 9. Known limits

- Separate database operations are not one ACID transaction; a crash between remote and local commit can leave a temporary mismatch. A durable attempt key supports retry/close and protects against delayed stale requests. No background reconciliation, retry scheduler, hold expiry or outbox yet.
- Driver matching is deterministic and manually retried on pending bookings, not geographically optimized. Delivery/cancel/reject release a reservation; no automatic reassignment queue or push notifications. Driver assignment is visible through GET /api/bookings/assigned.
- No client idempotency key for creating a new booking; repeated POST /api/bookings creates a new booking. Use GET /my before retrying a lost creation response.
- License verification is simulated. Distance is user-supplied. No payments, map, gateway, GPS or UI yet.
- Row locks are held while bounded inter-service calls execute; this simplifies serialization but can limit throughput.
- Reservation tombstones are kept indefinitely in this MVP. Plan retention and reconciliation before production.
- H2 tests are supplemental. PostgreSQL smoke test uses test data; production deployment and performance claims are out of scope.

## 10. Git

From your original Git repository, after copying and verifying:

    git status
    git add backend/booking-service backend/driver-service docs infrastructure README.md
    git diff --cached --stat
    git commit -m "feat: implement booking and driver microservices (M04-M05)"
    git push origin main

Confirm that no credentials or generated build output are staged. Do not force push. Next: M06 — API Gateway.

## Technical Interview Cheat Sheet

| Question | Answer |
|---|---|
| Why use RestClient? | Synchronous REST calls with explicit timeout handling. |
| Why not share entities between services? | Each service owns its database; contracts exchange IDs/DTOs. |
| Why use H2 tests plus PostgreSQL smoke tests? | Fast test isolation plus verification against real locking/data behavior. |
| What happens if reservation times out? | Booking stays pending; retry with its persisted UUID or release the specific attempt. |
| Why not use Kafka now? | REST is sufficient for a small MVP; async events and resilience are slated for M09. |
