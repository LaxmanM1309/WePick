# M07 — Tracking Service

## Process map

    Driver enters IN_TRANSIT in Booking Service
                   |
    Driver starts GPS demo / posts coordinates through Gateway
                   |
    Tracking Service validates JWT and calls Booking Service (same bearer)
                   |
    Check assigned driver + IN_TRANSIT --> persist tracking_locations in PostgreSQL
                   |
    customer/driver: history and latest REST + authorized WebSocket updates
                   |
    Frontend draws route in Leaflet / OpenStreetMap

## API contracts

All calls through http://localhost:8080 with Authorization: Bearer <JWT> except health and WS handshake. Tracking service port 8084, database wepick_tracking.

| Method / path | Body / query | Result |
|---|---|---|
| GET /api/tracking/health | none | 200 UP |
| GET /api/tracking/{id}/latest | none | 200 latest point, or 204 no points |
| GET /api/tracking/{id}/history | page=0&size=100 | 200 latest-first array, size 1–100 |
| POST /api/tracking/{id}/locations | {"latitude":11.5,"longitude":77.24} | 201 stored point |
| POST /api/tracking/{id}/simulate | {"start":{"latitude":11.5,"longitude":77.24},"end":{"latitude":11.0168,"longitude":76.9558},"steps":24} | 202 start accepted |
| POST /api/tracking/{id}/stop | none | 204 stopped (idempotent) |
| WS /ws/tracking | first text frame: bookingId + space + JWT | subscribed event, then location event(s) |

Location response: id, bookingId, latitude, longitude, recordedAt, simulated. Coordinates range from -90..90 latitude and -180..180 longitude. RecordedAt is server-generated. Index on booking_id,id. No cross-database foreign key.

Only the authenticated assigned driver may write while booking is IN_TRANSIT. Both booking owner and current assigned driver can read; other users get 404. Booking Service validates the original JWT and enforces ownership on every read, write, simulation tick and socket broadcast. No client-supplied driver ID. On downstream failure, fail closed; no coordinates returned.

## Simulation / WebSocket design

The driver explicitly starts the demo once IN_TRANSIT, using the UI or API. This replaces the earlier proposed internal start/stop endpoints: no extra coupling in M04 booking code; the tracking service rechecks status each tick. Linear interpolation emits 2–100 positions between supplied endpoints (including both endpoints). Default tick 2 seconds. The first point is persisted immediately, remaining points asynchronously. Duplicate running starts return 409; stop or final point removes the in-memory job. It also stops on expiry, delivery, loss of ownership or upstream failure. Job credentials live only in process memory. No real GPS, no road directions, no route accuracy promise. A restart loses active simulation jobs but not stored points.

The browser's first WS frame is e.g. `42 eyJ...` (JWT, no Bearer prefix). The server checks access before sending an acknowledgement `{"type":"subscribed"}`. Every roughly two seconds it rechecks access and sends the latest unseen location as JSON with type=location; a history query retrieves stored points missed between broadcasts. Unauthenticated connections close after ten seconds, unauthorized close code 1008, upstream failure 1011. Tokens are not in the URL and not logged. Origin allowlist matches the UI, maximum 100 sockets / 20 simulations in this single-node MVP. Actual throughput depends on service latency. No production fanout/backpressure, multi-instance coordination or token revocation service yet.

The frontend uses an OpenStreetMap tile layer and a polyline through observed simulated positions. Network access to OSM tiles is optional for the GPS coordinates/route overlay to render; attribution remains visible. No map API key required.

## Technical Interview Cheat Sheet

| Module | Question | Answer |
|---|---|---|
| M07.01 | Why a separate tracking service? | Location ingestion and distribution have different data and throughput characteristics from bookings. |
| M07.02 | Why index (booking_id,id)? | Efficient bounded newest-first lookup and history for one trip. |
| M07.03 | Why validate coordinates and assigned driver? | Avoid invalid points and prevent unauthorized location injection. |
| M07.04 | What is linear interpolation? | start + (end − start) × fraction, for evenly spaced demo samples. |
| M07.05 | Why paginate location history? | Bound query and response size as points accumulate. |
| M07.06 | What is a WebSocket? | A persistent full-duplex connection established by an HTTP upgrade. |
| M07.07 | How is real-time data delivered? | Authorized live socket periodically sends new latest saved locations. |
| M07.08 | What does Leaflet do? | Renders map tiles, coordinate markers and observed polyline in the browser. |
| M07.09 | Why authorize each subscription and recheck? | Booking assignment/expiry can change after a socket connects. |
| M07.10 | What is the difference between unit and integration tests? | Unit checks interpolation; HTTP/H2 tests validate storage and auth; real smoke tests validate cross-service routing. |
