# M06 — API Gateway and Service Communication

## Architecture / process map

    Browser / Postman :5173
              |
              | HTTP + Bearer JWT; WebSocket upgrade
              v
    Spring Cloud Gateway :8080 (no database)
       | users :8081 | bookings :8082 | drivers :8083 | tracking :8084
       |               |
       |               +--> driver REST (internal secret; direct network)
       |                                   tracking --> booking REST (user bearer)
       +--> /ws/tracking --> tracking WebSocket

## Implementation

- Spring Boot 4.2.1 + Spring Cloud Gateway WebFlux 2026.0.1 BOM, Java 21.
- RouteLocator preserves paths and method/body: /api/users/**, /api/bookings/**, /api/drivers/**, /api/tracking/**, /ws/tracking.
- Public exact endpoints: POST register/login, GET service health, GET /actuator/health and the WebSocket upgrade. Protected APIs require signed HS256 bearer JWT including user ID, role, issuer and future expiry. Individual services retain endpoint-level role and ownership checks.
- The WebSocket upgrade is deliberately public because browser WebSocket clients cannot attach an Authorization header. The first application frame must authenticate and identify the booking before any location data is returned.
- Reject /internal paths, encoded paths, traversal and semicolons; strip X-WePick-Internal-Secret from external requests. Do not expose downstream ports publicly.
- CORS uses exact configured origins (defaults: localhost:5173 and 127.0.0.1:5173); allows Authorization, Content-Type, GET/POST/PATCH/OPTIONS. No wildcard credential allowance.
- Gateway upstream connect timeout: 2 s; response timeout: 15 s. Connection and DNS failures map to 503; response timeout maps to 504 when uncommitted. No automatic mutation retries.
- Service-to-service calls remain bounded and use environment-based addresses; static configuration is appropriate for the initial five-service MVP. Eureka/Consul not required while running one instance per service. Adopt discovery/load balancing with replicas later.
- Configuration: JWT_SECRET, JWT_ISSUER, USER_SERVICE_URL, BOOKING_SERVICE_URL, DRIVER_SERVICE_URL, TRACKING_SERVICE_URL, TRACKING_WS_URL, CORS_ORIGINS. See application.properties for local defaults.

## Technical Interview Cheat Sheet

| Module | Question | Answer |
|---|---|---|
| M06.01 | What is Spring Cloud Gateway? | A reactive reverse proxy that supplies a common ingress and routing/filtering layer. |
| M06.02 | What is a route predicate? | A condition selecting which downstream service handles a request. |
| M06.03 | Why validate JWT twice? | The edge rejects invalid tokens early; each service owns resource authorization. |
| M06.04 | Why communicate via REST instead of a shared database? | Independent ownership and explicit network contracts protect service boundaries. |
| M06.05 | Why use connect/read deadlines and not blindly retry POST? | Bound resource use; a timed-out mutation may already have committed. |
| M06.06 | When would Eureka be useful? | Dynamic instances need discovery and possibly client-side load balancing. |
| M06.07 | What does CORS do? | Browser-enforced cross-origin permission; not a replacement for authentication. |
| M06.08 | How do we test the gateway? | Stub upstreams for route/header/auth and use a real local five-service smoke flow. |
