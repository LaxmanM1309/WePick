# WePick — M06 to M08 local runbook (Windows)

## 1. Copy into your existing monorepo

Extract the ZIP in another directory. Copy backend/api-gateway, backend/tracking-service, frontend, the new infrastructure files, docs and README into your existing repo. Keep your .git folder and existing local config. M01–M05 source has not been changed. The complete bundle includes it only for convenience. Do not copy over local secrets or commit tokens. Confirm Java 21 and Node 22.16+ (Node 24 recommended).

## 2. Create the fourth database

In pgAdmin, connect as postgres to database postgres and execute once:

    CREATE DATABASE wepick_tracking OWNER wepick_user;

Skip if it already exists; infrastructure/postgres/m07.sql contains the same command. Existing users/bookings/drivers DBs are unchanged.

## 3. Set environment variables

Reuse your existing DB_PASSWORD, JWT_SECRET and WEPICK_INTERNAL_SECRET. JWT_SECRET is the same Base64 HS256 secret for all services; WEPICK_INTERNAL_SECRET is separate. Set them in each service Run Configuration in IntelliJ or in each PowerShell terminal:

    $env:DB_PASSWORD = "<existing database password>"
    $env:JWT_SECRET = "<existing Base64 JWT secret>"
    $env:WEPICK_INTERNAL_SECRET = "<existing 32+ character internal secret>"

Use your own values. DB_USERNAME defaults to wepick_user and JWT_ISSUER defaults to wepick-user-service. Set JWT_SECRET even for gateway (no database required). Keep server-side credentials away from frontend environment variables.

## 4. Launch the five services

Open five terminals from the existing repository root; after setting environment variables in each terminal:

    cd backend\user-service
    .\mvnw.cmd spring-boot:run

    cd backend\driver-service
    .\mvnw.cmd spring-boot:run

    cd backend\booking-service
    .\mvnw.cmd spring-boot:run

    cd backend\tracking-service
    .\mvnw.cmd spring-boot:run

    cd backend\api-gateway
    .\mvnw.cmd spring-boot:run

If wrapper download fails, check your network or use a globally installed Maven 3.9+ compatible with Spring Boot. Do not change dependency versions blindly. Start order is recommended, not mandatory. Check localhost ports 8081, 8083, 8082, 8084, 8080 /actuator/health. The Gateway's health is its own process health; check each upstream separately.

## 5. Launch frontend in sixth terminal

    cd frontend
    npm ci
    npm run dev

Open http://localhost:5173. By default the browser calls http://localhost:8080. If needed copy .env.example to .env.local and set VITE_API_URL. If frontend host changes, set CORS_ORIGINS on both gateway and tracking service to an explicit allowed browser origin.

## 6. Demonstrate customer and driver flow (two browser profiles/tabs)

1. Register a driver; create a license profile; set Available.
2. In a separate browser tab register a customer. Create CAR relocation Sathy → Coimbatore, 50 km. Estimate should be ₹900; confirm.
3. On driver dashboard refresh, select assigned booking and Accept.
4. Mark Picked up, then Start transit.
5. In driver tracking section choose demo route and Start demo GPS.
6. Customer refreshes/selects the trip to see location updates and map. Wait approximately 46 seconds for 24 points with default interval, or stop earlier.
7. Driver marks Delivered. Customer sees delivery and saved location history; driver goes Available.
8. If no driver matched, customer selects pending trip and clicks Find a driver after driver is Available. Use a fresh isolated DB for reproducible tests.

## 7. REST verification through gateway

- GET http://localhost:8080/api/users/health
- GET http://localhost:8080/api/bookings/health
- GET http://localhost:8080/api/drivers/health
- GET http://localhost:8080/api/tracking/health
- GET /api/bookings/my without JWT -> 401
- POST /internal/drivers/reserve through gateway -> 404, even with JWT
- Follow M04_M05_RUNBOOK.md and TRACKING_SERVICE.md for request bodies. Use gateway base for public APIs; internal API calls stay on direct service URLs.
- Browser WS handshake requires first application text frame: booking ID, space, access token. Never paste live token into a public URL.

## 8. Run tests

    cd backend\api-gateway
    .\mvnw.cmd test
    cd ..\tracking-service
    .\mvnw.cmd test
    cd ..\..\frontend
    npm ci
    npm test
    npm run build

Optional mocked browser test (requires frontend dependencies and installed browser):

    python -m pip install playwright
    python -m playwright install chromium
    python infrastructure\scripts\ui_mock_m08.py

Run test from repo root. The mock browser test does not prove real service integration. With PostgreSQL and five services running, from repo root use **isolated test databases** (creates demo users, profiles, bookings and location data):

    python -m pip install websockets
    python infrastructure\scripts\smoke_m06_m08.py

The real script uses gateway routes and checks auth, correct assignment, lifecycle, inaccessible tracking, two WebSocket position events, and retained location history. See M06_M08_VERIFICATION.md for actual validation status.

## 9. Git commit after review

    git status
    git add backend/api-gateway backend/tracking-service frontend infrastructure docs README.md .gitignore
    git diff --cached --stat
    git commit -m "feat: add API gateway, live tracking and React MVP (M06-M08)"
    git push origin main

Check no .env.local, generated build files, tokens or DB data are staged. Do not force push or replace the .git folder. No remote changes were made here.

## 10. Next checkpoint

M09 scalability is still pending. M10 Docker/CI/production deployment still pending. The current implementation is a local MVP with simulated location, demo driver verification, user-supplied distance, and no real payments.
