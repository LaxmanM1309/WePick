# WePick — Development Modules

## M01 — Project Initialization

- M01.01 — Development environment verification
- M01.02 — Repository structure and documentation
- M01.03 — Spring Initializr and User Service setup
- M01.04 — PostgreSQL database configuration
- M01.05 — First REST endpoint and Actuator health check
- M01.06 — Application verification and initial Git commit

Completion criteria: User Service runs on port 8081, connects to PostgreSQL and exposes a working health endpoint.

## M02 — Database Design and API Planning

- M02.01 — Functional requirements and use cases
- M02.02 — Microservice responsibilities
- M02.03 — Entity relationships and ER diagrams
- M02.04 — Database schema design
- M02.05 — REST API contracts
- M02.06 — Booking lifecycle and status transitions

Completion criteria: Documented database schemas, service boundaries and API contracts.

## M03 — User Service

- M03.01 — User entity and role enumeration
- M03.02 — Repository layer
- M03.03 — Request and response DTOs
- M03.04 — User service and business logic
- M03.05 — Registration API
- M03.06 — Validation and global exception handling
- M03.07 — Spring Security and password hashing
- M03.08 — JWT generation and validation
- M03.09 — Login API
- M03.10 — Role-based authorization
- M03.11 — User profile APIs
- M03.12 — Testing and documentation

Completion criteria: Customers and drivers can register, log in and access authorized endpoints.

## M04 — Booking Service

- M04.01 — Spring Boot service initialization
- M04.02 — Booking database and entities
- M04.03 — Booking status enumeration
- M04.04 — Booking DTOs and repository
- M04.05 — Fare estimation logic
- M04.06 — Create booking API
- M04.07 — Booking retrieval and history
- M04.08 — Booking status transitions
- M04.09 — Booking cancellation
- M04.10 — Testing and documentation

Completion criteria: Customers can create, retrieve and cancel vehicle relocation bookings.

## M05 — Driver Service

- M05.01 — Service initialization
- M05.02 — Driver profile and database
- M05.03 — Driver availability management
- M05.04 — Driver verification status
- M05.05 — Driver matching logic
- M05.06 — Booking assignment
- M05.07 — Accept and reject booking
- M05.08 — Prevent duplicate assignments
- M05.09 — Journey start and completion
- M05.10 — Testing and documentation

Completion criteria: Available drivers can receive and accept relocation requests.

## M06 — API Gateway and Service Communication

- M06.01 — Spring Cloud Gateway initialization
- M06.02 — Route configuration
- M06.03 — JWT validation and security
- M06.04 — REST-based inter-service communication
- M06.05 — Timeout and error handling
- M06.06 — Service discovery evaluation
- M06.07 — CORS configuration
- M06.08 — End-to-end backend testing

Completion criteria: Clients can access the backend through a unified API Gateway.

## M07 — Tracking Service

- M07.01 — Service initialization
- M07.02 — GPS location data model
- M07.03 — Location ingestion REST API
- M07.04 — Simulated GPS generator
- M07.05 — Location history
- M07.06 — WebSocket configuration
- M07.07 — Real-time location broadcasting
- M07.08 — Map and routing integration
- M07.09 — Tracking authorization
- M07.10 — Testing and documentation

Completion criteria: Customers can track their assigned vehicle using simulated GPS updates.

## M08 — React Frontend

- M08.01 — React and TypeScript initialization
- M08.02 — Tailwind CSS and design system
- M08.03 — Landing page
- M08.04 — Registration and login
- M08.05 — Authentication state management
- M08.06 — Customer dashboard
- M08.07 — Booking and fare estimation UI
- M08.08 — Driver dashboard
- M08.09 — Booking status and history
- M08.10 — Real-time tracking map
- M08.11 — API integration and error handling
- M08.12 — End-to-end MVP testing

Completion criteria: A complete working customer-to-driver relocation workflow.

## M09 — Scalability and Advanced Backend

- M09.01 — Redis introduction
- M09.02 — Cache frequently accessed data
- M09.03 — Store latest GPS coordinates
- M09.04 — Apache Kafka introduction
- M09.05 — Event producers and consumers
- M09.06 — Booking and driver assignment events
- M09.07 — Asynchronous notifications
- M09.08 — GPS event streaming
- M09.09 — Idempotency and retry handling
- M09.10 — Circuit breakers and resilience
- M09.11 — Geofencing and route deviation
- M09.12 — Performance and load testing

Completion criteria: Demonstrable caching, asynchronous communication and resilience.

## M10 — Production Readiness

- M10.01 — JUnit and Mockito testing
- M10.02 — Integration testing with Testcontainers
- M10.03 — Dockerfiles for each microservice
- M10.04 — Docker Compose
- M10.05 — Prometheus metrics collection
- M10.06 — Grafana dashboards
- M10.07 — Centralized logging
- M10.08 — GitHub Actions CI/CD
- M10.09 — Cloud deployment
- M10.10 — API documentation
- M10.11 — Architecture documentation
- M10.12 — Final README and project demonstration

Completion criteria: Deployable, tested, monitored and documented portfolio project.

## Optional Future Modules

- M11 — Payment Service
- M12 — Advanced Security Service
- M13 — AI/ML Service
- M14 — Actual smartphone GPS integration

These modules are not required for the initial project. Implement only after discussing their necessity.
