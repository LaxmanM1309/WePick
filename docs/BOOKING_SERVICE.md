# M04 — Booking Service

Port: 8082 | Database: wepick_bookings | Package: com.wepick.booking

## Data flow

Customer JWT -> SecurityFilterChain -> BookingController -> BookingService / BookingWorkflow -> BookingRepository -> PostgreSQL.
BookingWorkflow -> DriverClient (REST, M05).

All IDs are Long values from their owning services. Booking.customerId and Booking.driverId are User Service user IDs. There are no cross-database foreign keys. The driver profile has its own separate primary key.

## M04.01 — Initialization

Separate Maven wrapper, Java 21, Spring Boot 4.2.1 (same version as existing User Service), Spring Web MVC, Spring Data JPA, validation, security, JWT, PostgreSQL and Actuator. GET /api/bookings/health and GET /actuator/health are public.

### Technical Interview Cheat Sheet — M04.01

| Question | Answer |
|---|---|
| Why a separate service? | Independent deployment and ownership of booking data. |
| What is Actuator? | A Spring Boot module offering operational health and metrics endpoints. |

## M04.02 — Database and entities

Booking.java stores customer, assigned driver, pickup/drop, vehicle, distance, estimated fare, state, timestamps and optimistic version. Indexes cover customer, driver and status queries. Cross-service IDs are scalar fields. A private nullable UUID reservationKey records the current driver assignment attempt.

### Technical Interview Cheat Sheet — M04.02

| Question | Answer |
|---|---|
| What does @Entity do? | Maps a Java class to a persistent database entity. |
| Why index customer_id and driver_id? | To avoid scanning all bookings when listing a user's history. |

## M04.03 — Status enumeration

PENDING -> DRIVER_ASSIGNED -> ACCEPTED -> PICKED_UP -> IN_TRANSIT -> DELIVERED.

Rejection: DRIVER_ASSIGNED -> PENDING (clear driver and exclude that driver from the next attempt).

Cancellation: PENDING / DRIVER_ASSIGNED / ACCEPTED -> CANCELLED. Both CANCELLED and DELIVERED are terminal.

BookingStatus.canTransitionTo defines legal transitions; BookingWorkflow checks each operation and the actor before writing.

### Technical Interview Cheat Sheet — M04.03

| Question | Answer |
|---|---|
| What is a state machine? | States with explicit permitted transitions. |
| Why store enum as STRING? | Readability and protection from enum ordinal reordering. |

## M04.04 — DTOs and repository

CreateBookingRequest / EstimateRequest validate request fields. BookingResponse does not expose internal reservation keys or database versions. BookingPage wraps pagination metadata. BookingRepository uses Spring Data JPA and SELECT FOR UPDATE for workflow changes.

### Technical Interview Cheat Sheet — M04.04

| Question | Answer |
|---|---|
| Why DTOs rather than entities? | Separate API contract from persistence and avoid exposing internal fields. |
| Why pessimistic row locking? | Serialize conflicting state changes for a booking. |

## M04.05 — Fare estimation

Fare = base + distance * per-km rate, in INR. CAR: 300 + 12/km. BIKE: 150 + 6/km. BigDecimal with scale 2 and HALF_UP rounding. Estimated distance is user supplied in MVP, not a routing-engine calculation.

### Technical Interview Cheat Sheet — M04.05

| Question | Answer |
|---|---|
| Why BigDecimal for money? | Avoid binary floating-point representation errors. |
| Is the fare authoritative? | It is server-calculated from user-supplied distance; route-based distance validation is future work. |

## M04.06 — Create booking

POST /api/bookings creates a PENDING booking and returns 201 with Location header. Customer identity is obtained from the signed JWT, never the request body. When driver matching is enabled, creation commits before the best-effort remote assignment. With no driver or unavailable Driver Service, the persisted booking remains PENDING. POST /api/bookings/{id}/assign retries explicitly.

### Technical Interview Cheat Sheet — M04.06

| Question | Answer |
|---|---|
| Why commit before calling another service? | A remote failure must not remove an already accepted customer booking. |
| Why 201? | A new resource was created and Location identifies it. |

## M04.07 — Retrieval and history

GET /api/bookings/my?page=0&size=20 (customer)
GET /api/bookings/assigned?page=0&size=20 (driver)
GET /api/bookings/{id} (owner or assigned driver only)

Limit size to 100. Sort descending by createdAt then id. Requests for another user's booking return 404 rather than exposing its existence.

### Technical Interview Cheat Sheet — M04.07

| Question | Answer |
|---|---|
| What is pagination? | Retrieve a bounded subset of records plus navigation metadata. |
| What is IDOR? | Unauthorized access by manipulating an object identifier; check ownership server-side. |

## M04.08 — Transitions

Drivers can accept/reject only their assigned booking. After acceptance, PATCH /api/bookings/{id}/status progresses one step at a time: PICKED_UP, IN_TRANSIT, DELIVERED. Invalid transitions return 409. Same-state retries for accept/advance return the current result. @Version provides optimistic conflict detection and booking row locking serializes local commands.

### Technical Interview Cheat Sheet — M04.08

| Question | Answer |
|---|---|
| What is optimistic locking? | A version check detects conflicting updates. |
| Why lock the booking row as well? | Serializes commands that have external side effects before committing local state. |

## M04.09 — Cancellation

PATCH /api/bookings/{id}/cancel only for the owning customer before pickup. Releases a possible active driver reservation using its private attempt key, then sets CANCELLED. Repeated cancellation returns the current result. If Driver Service is unreachable and a reservation may exist, return 503 and retry rather than silently leaking the reservation.

### Technical Interview Cheat Sheet — M04.09

| Question | Answer |
|---|---|
| Is cancelling idempotent? | Repeating successful cancellation leaves the same final state. |
| Why release by reservation key? | A stale release must not affect a newer assignment. |

## M04.10 — Tests and documentation

FareAndStatusTest checks amounts and legal transitions. BookingApiTest starts the HTTP server with H2 and tests authentication, validation, ownership, pagination, cancellation, driver journey, rejection and timeout retry; DriverClient is mocked there. The real PostgreSQL integration is covered by the smoke workflow when the three services run against local PostgreSQL. See M04_M05_RUNBOOK.md for setup.

### Technical Interview Cheat Sheet — M04.10

| Question | Answer |
|---|---|
| What is a unit test? | An isolated test of a function or component. |
| What is an integration test? | A test of multiple collaborating components, such as HTTP, security and database. |

## Public REST contract

| Method | Path | Role | Success |
|---|---|---|---|
| GET | /api/bookings/health | Public | 200 |
| POST | /api/bookings/estimate | CUSTOMER | 200 |
| POST | /api/bookings | CUSTOMER | 201 |
| GET | /api/bookings/my | CUSTOMER | 200 |
| GET | /api/bookings/assigned | DRIVER | 200 |
| GET | /api/bookings/{id} | Participant | 200 |
| POST | /api/bookings/{id}/assign | CUSTOMER owner | 200 |
| PATCH | /api/bookings/{id}/cancel | CUSTOMER owner | 200 |
| PATCH | /api/bookings/{id}/accept | Assigned DRIVER | 200 |
| PATCH | /api/bookings/{id}/reject | Assigned DRIVER | 200 |
| PATCH | /api/bookings/{id}/status | Assigned DRIVER | 200 |

Estimate request: {"vehicleType":"CAR","distanceKm":50}.
Create request: {"pickupLocation":"Sathy","dropLocation":"Coimbatore","vehicleType":"CAR","distanceKm":50}.
Status request: {"status":"PICKED_UP"}.
Error responses: 400 validation, 401 unauthenticated, 403 wrong role, 404 absent/not owned, 409 state conflict, 503 remote unavailable.
