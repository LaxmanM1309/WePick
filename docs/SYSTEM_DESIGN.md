# WePick — System Design

## 1. Project Objective

Build a resume-worthy microservices-based vehicle relocation platform within 19 days, with approximately 38 hours of development effort.

The platform connects vehicle owners with drivers and supports booking, fare estimation, driver assignment and simulated real-time vehicle tracking.

## 2. Functional Requirements

- Customer and driver registration and login
- JWT authentication and role-based authorization
- Vehicle relocation booking
- Distance-based fare estimation
- Driver availability and automated assignment
- Driver acceptance and rejection
- Booking lifecycle management
- Simulated GPS tracking using WebSocket
- Customer and driver dashboards
- Booking history

## 3. Architecture

Microservices architecture using Java, Spring Boot, Maven, PostgreSQL, React and TypeScript.

| Service          | Port | Database        |
| ---------------- | ---- | --------------- |
| API Gateway      | 8080 | None            |
| User Service     | 8081 | wepick_users    |
| Booking Service  | 8082 | wepick_bookings |
| Driver Service   | 8083 | wepick_drivers  |
| Tracking Service | 8084 | wepick_tracking |
| React Frontend   | 5173 | None            |

Services communicate through synchronous REST APIs. Tracking uses WebSocket. Each service owns its database on a shared PostgreSQL server.

Cross-service references use IDs rather than foreign keys or JPA entity relationships.

## 4. Database Entities

### User

Table: users

- id: Long, primary key
- name: String
- email: String, unique
- passwordHash: String
- phone: String
- role: CUSTOMER or DRIVER
- createdAt: Instant

### Booking

Table: bookings

- id: Long, primary key
- customerId: Long
- driverId: Long, nullable
- pickupLocation: String
- dropLocation: String
- vehicleType: CAR or BIKE
- distanceKm: BigDecimal
- estimatedFare: BigDecimal
- status: BookingStatus
- createdAt: Instant
- updatedAt: Instant

### Driver

Table: drivers

- id: Long, primary key
- userId: Long, unique
- licenseNumber: String, unique
- availability: AVAILABLE, RESERVED, BUSY or OFFLINE
- createdAt: Instant

### TrackingLocation

Table: tracking_locations

- id: Long, primary key
- bookingId: Long
- latitude: Double
- longitude: Double
- recordedAt: Instant

Required fields are non-null unless specified otherwise. Use positive distances, non-negative fares and valid coordinate ranges.

Indexes: booking customerId, driverId, status and tracking bookingId.

## 5. Entity Relationships

- User to Driver: one-to-zero-or-one
- Customer to Booking: one-to-many
- Driver to Booking: one-to-many
- Booking to TrackingLocation: one-to-many

These are logical relationships across independent databases.

## 6. Fare Calculation

Fare = Base Fare + Distance × Rate Per Kilometre

| Vehicle | Base Fare | Rate/km |
| ------- | --------- | ------- |
| CAR     | INR 300   | INR 12  |
| BIKE    | INR 150   | INR 6   |

Rates are illustrative. Distance is supplied as an input for the MVP.

Use BigDecimal for monetary calculations.

## 7. API Contracts

### User Service

- POST /api/users/register
- POST /api/users/login
- GET /api/users/me
- GET /api/users/health

### Booking Service

- POST /api/bookings/estimate
- POST /api/bookings
- GET /api/bookings/my
- GET /api/bookings/assigned
- GET /api/bookings/{id}
- PATCH /api/bookings/{id}/cancel
- PATCH /api/bookings/{id}/accept
- PATCH /api/bookings/{id}/reject
- PATCH /api/bookings/{id}/status

### Driver Service

- POST /api/drivers/profile
- GET /api/drivers/me
- PATCH /api/drivers/availability
- POST /internal/drivers/reserve
- PATCH /internal/drivers/{id}/availability

### Tracking Service

- POST /internal/tracking/{bookingId}/start
- POST /internal/tracking/{bookingId}/stop
- GET /api/tracking/{bookingId}/latest
- GET /api/tracking/{bookingId}/history
- WebSocket /ws/tracking

Internal endpoints are not exposed through public gateway routes.

## 8. Booking Lifecycle

PENDING → DRIVER_ASSIGNED → ACCEPTED → PICKED_UP → IN_TRANSIT → DELIVERED

Alternative transitions:

- PENDING → CANCELLED
- DRIVER_ASSIGNED → PENDING (driver rejection)
- DRIVER_ASSIGNED → CANCELLED
- ACCEPTED → CANCELLED

DELIVERED and CANCELLED are terminal states.

## 9. Driver Assignment

1. Create booking with PENDING status.
2. Request an available driver.
3. Atomically reserve the driver.
4. Assign driver to booking.
5. Wait for driver acceptance.
6. Mark driver BUSY upon acceptance.
7. Release reservation upon rejection or eligible cancellation.
8. Mark driver AVAILABLE after delivery.

If no driver is available, retain PENDING status.

Use transactional driver reservation to prevent double assignment. Compensate for failed cross-service assignments by releasing reservations where possible.

## 10. Security

- BCrypt password hashing
- JWT authentication
- CUSTOMER and DRIVER roles
- Request validation
- Resource ownership verification
- Environment variables for credentials
- No hardcoded secrets
- Validate authenticated identities rather than trusting client-supplied user IDs
- Restrict tracking subscriptions to authorized booking participants

## 11. MVP Scope Restrictions

Excluded from the initial 19-day implementation:

- Kafka
- Redis
- Kubernetes
- Prometheus and Grafana
- Real payment processing
- Real GPS hardware
- AI integration
- Advanced production infrastructure

GPS tracking will use simulated coordinates. Docker Compose is planned for reproducible local deployment.

## 12. Implementation Order

1. User Service
2. Booking Service
3. Driver Service
4. API Gateway
5. Tracking Service
6. React frontend
7. Docker Compose
8. Integration testing and documentation

## 13. Completion Criteria

A customer can register, log in, create a relocation booking, receive a driver assignment, view trip progress, track simulated vehicle movement and see the completed booking.

A driver can register, create a driver profile, manage availability, accept bookings and update trip status.

The complete workflow must be demonstrable locally and documented on GitHub.


## 14. M04/M05 implementation refinements

- Booking.driverId refers to the driver's **User Service user ID**; Driver.id is the separate profile primary key.
- Booking has optimistic version, lastRejectedDriverId and a nullable private reservationKey (UUID).
- Driver has verificationStatus, activeBookingId and activeReservationKey (each active reference uniquely constrained), version and timestamps. A separate ReservationAttempt table stores the UUID, bookingId, closed flag, timestamp and version.
- POST /api/bookings/{id}/assign retries matching. The booking service commits a durable attempt key before REST. Driver Service row-locks reservation attempts and candidate drivers, returns the same reservation on retry, and permanently closes released/no-match attempts to block stale calls.
- PATCH /internal/drivers/{userId}/availability accepts only BUSY for the specified booking and UUID. POST /internal/drivers/reservations/{bookingId}/release accepts the UUID in its body. Internal endpoints require X-WePick-Internal-Secret; do not route them through the public gateway.
- Driver verification is simulated by default for the local demo. A new profile starts OFFLINE. Real verification, geospatial matching and automatic retries are deferred.
- Backend services independently validate User Service JWTs. REST calls have bounded connection/read timeouts. No distributed transaction; idempotent commands and manual retry address recoverable inconsistencies.
- Booking history is paginated with a limit of 100 and deterministic order. Invalid transitions return 409; inaccessible booking IDs return 404.
- See BOOKING_SERVICE.md, DRIVER_SERVICE.md and M04_M05_RUNBOOK.md for exact implemented API contracts and limitations. This section supersedes earlier API/schema details where they differ.

## 15. M06–M08 refinements

- Gateway is a reactive Spring Cloud Gateway application, explicitly allowing only public API paths and the tracking WebSocket upgrade. Static upstream URLs for local deployment and exact CORS origins are configurable.
- Tracking service owns tracking_locations (booking ID and sequential ID index). Driver-authenticated POST /api/tracking/{id}/locations or /simulate is permitted only in IN_TRANSIT. Stop with POST /api/tracking/{id}/stop. These public authenticated commands supersede the originally proposed internal start/stop APIs to avoid modifying the M04 workflow.
- Tracking forwards the original JWT to Booking Service to validate participant ownership on each REST request, scheduled step, and WebSocket broadcast. No private internal routes are exposed.
- WebSocket first frame is bookingId + space + JWT; unauthorized clients receive no positions. Each simulation is an in-memory linear interpolation job, not actual road routing; persisted history survives restarts.
- React TypeScript with Tailwind and Leaflet, sessionStorage JWT, separate role-based dashboards, live simulated location and fallback polling. Frontend calls the gateway only. See GATEWAY.md, TRACKING_SERVICE.md, FRONTEND.md and M06_M08_RUNBOOK.md.
