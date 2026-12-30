# M05 — Driver Service

Port: 8083 | Database: wepick_drivers | Package: com.wepick.driver

## Data flow

Driver JWT -> DriverController -> DriverService -> DriverRepository -> PostgreSQL.
Booking Service -> internal authenticated REST API -> ReservationService -> Driver/ReservationAttempt repositories.

Booking Service owns the booking lifecycle; Driver Service owns the driver's profile, verification and availability.

## M05.01 — Initialization

Java 21 and Spring Boot 4.2.1, own Maven wrapper, own database and health endpoints. It uses the same JWT contract as M03. Internal routes require X-WePick-Internal-Secret (separate from the user JWT).

### Technical Interview Cheat Sheet — M05.01

| Question | Answer |
|---|---|
| What is database-per-service? | Each service exclusively owns its schema and writes its own data. |
| Why authenticate internal routes? | Not exposing them at the gateway alone does not prevent unauthorized direct calls. |

## M05.02 — Driver profile

POST /api/drivers/profile creates one profile per driver User Service user ID. License numbers are normalized and unique. New profiles start OFFLINE; profile IDs differ from user IDs. GET /api/drivers/me returns the actor's profile.

### Technical Interview Cheat Sheet — M05.02

| Question | Answer |
|---|---|
| Why a unique constraint? | The database enforces uniqueness even under concurrent requests. |
| Why use the JWT userId? | Prevent creation or mutation on behalf of other drivers. |

## M05.03 — Availability

OFFLINE / AVAILABLE are driver-controlled. RESERVED / BUSY are system-controlled. A reserved or active driver cannot change availability until released.

### Technical Interview Cheat Sheet — M05.03

| Question | Answer |
|---|---|
| Why separate availability from booking status? | Each service owns one responsibility and can enforce its own invariant. |
| Why lock availability updates? | To avoid changing availability while the matching operation is reserving the same driver. |

## M05.04 — Verification

PENDING, VERIFIED, REJECTED. Local MVP setting DRIVER_DEMO_AUTO_VERIFY=true (default) marks a valid-format profile VERIFIED; this is simulated, not actual license verification. Set it false to create PENDING profiles; they cannot become available. No administrator approval or real KYC implementation exists yet.

### Technical Interview Cheat Sheet — M05.04

| Question | Answer |
|---|---|
| Is this real identity verification? | No; it demonstrates a verification state and its matching gate only. |
| Why prevent unverified drivers becoming available? | Enforce eligibility rules before matching. |

## M05.05 — Matching

First available verified driver in ascending profile ID order, excluding the last rejecting driver's user ID. Uses indexed candidate selection, then rechecks eligibility under a row lock. No location, distance, vehicle capability or ML ranking in this MVP.

### Technical Interview Cheat Sheet — M05.05

| Question | Answer |
|---|---|
| What is deterministic matching? | The same eligible input ordering gives a predictable candidate order. |
| Why recheck after locking? | Availability may have changed while the transaction waited for the row. |

## M05.06 — Booking assignment

Booking Service persists an attempt UUID before calling POST /internal/drivers/reserve. Driver Service serializes requests on ReservationAttempt and reserves the eligible driver. Response contains driver user ID. Booking Service then records DRIVER_ASSIGNED. No candidate yields 204 and PENDING; customer can retry explicitly.

### Technical Interview Cheat Sheet — M05.06

| Question | Answer |
|---|---|
| Why a reservation attempt ID? | It uniquely identifies retries and prevents stale release/re-reserve after close. |
| What is eventual consistency? | Independent services may briefly differ but converge when their retry workflow succeeds. |

## M05.07 — Accept and reject

Driver lists GET /api/bookings/assigned. Accept sets driver BUSY then booking ACCEPTED; reject releases the reservation, clears the driver from the booking and returns it to PENDING. A retry using the same UUID is safe; a subsequent assignment creates a new UUID and excludes the last rejecting driver.

### Technical Interview Cheat Sheet — M05.07

| Question | Answer |
|---|---|
| Why check the assigned driver? | Driver role alone does not authorize every booking. |
| What is idempotency? | Retrying an operation must not repeat or duplicate its intended side effect. |

## M05.08 — Duplicate prevention

- Pessimistic row locks on candidate driver records serialize availability changes.
- Unique nullable active_booking_id prevents two drivers reserving one booking.
- Unique nullable active_reservation_key prevents a duplicate active reservation attempt.
- ReservationAttempt uses UUID primary key, booking ID, closed flag and version. Closed attempts are durable tombstones, so a late reserve after release returns no driver. Concurrent initial insertion conflict returns 409 for retry.
- Booking row locks serialize local accept/reject/cancel/deliver operations.
- Closed reservation records are retained for this MVP; retention/reconciliation jobs are future work.

### Technical Interview Cheat Sheet — M05.08

| Question | Answer |
|---|---|
| What is a race condition? | The outcome wrongly depends on concurrent execution ordering. |
| What does SELECT FOR UPDATE do? | Acquires row-level write locks until the transaction completes. |
| Why a database constraint as well? | It is the final invariant even if application-level checks race. |

## M05.09 — Journey start and completion

The driver advances ACCEPTED -> PICKED_UP -> IN_TRANSIT -> DELIVERED through Booking Service. The driver stays BUSY until completion. Final delivery releases the specific reservation and returns driver AVAILABLE. Cancellation and rejection release it too.

### Technical Interview Cheat Sheet — M05.09

| Question | Answer |
|---|---|
| What is a compensating operation? | A separate business operation undoing an earlier cross-service effect. |
| Is this a distributed ACID transaction? | No; local transactions, idempotent REST, durable attempt keys and manual retry provide MVP recovery. |

## M05.10 — Tests and documentation

DriverApiTest starts the HTTP server with H2 and checks authorization, profile validation, internal authentication, availability, matching, release, concurrent bookings and late/stale request behavior. Use the runbook and smoke script to verify all three services with PostgreSQL.

### Technical Interview Cheat Sheet — M05.10

| Question | Answer |
|---|---|
| How is concurrency tested? | Start two simultaneous reservation operations and assert only one gets the available driver. |
| Why test with the real database too? | H2 cannot prove PostgreSQL-specific locking and isolation behavior. |

## REST contracts

| Method | Path | Auth | Success |
|---|---|---|---|
| GET | /api/drivers/health | Public | 200 |
| POST | /api/drivers/profile | DRIVER JWT | 201 |
| GET | /api/drivers/me | DRIVER JWT | 200 |
| PATCH | /api/drivers/availability | DRIVER JWT | 200 |
| POST | /internal/drivers/reserve | Internal secret | 200 / 204 |
| PATCH | /internal/drivers/{userId}/availability | Internal secret | 204 |
| POST | /internal/drivers/reservations/{bookingId}/release | Internal secret | 204 |

Internal endpoints are intended exclusively for Booking Service. Reserve body: {"bookingId":1,"reservationKey":"<UUID>","excludedDriverId":null}. Accept body: {"bookingId":1,"reservationKey":"<UUID>","availability":"BUSY"}. Release body: {"reservationKey":"<UUID>"}.
