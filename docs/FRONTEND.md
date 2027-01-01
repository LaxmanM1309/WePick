# M08 — React Frontend

## App flow

    Landing → Register / login → sessionStorage bearer session
               | CUSTOMER                    | DRIVER
               v                             v
          Estimate fare                 Create driver profile
          Confirm booking               Set AVAILABLE
          Assign / cancel               Accept / reject
          View status                   Picked up → in transit → delivered
          Track location  <------------- Start simulated GPS
          History                       Assigned trip list

## Design and functionality

React 19 + TypeScript, Vite, Tailwind CSS 4, Leaflet. Responsive original WePick green/white design, keyboard-focus styles and labeled fields. No mocked data in the production app. Landing includes a clearly illustrative example. Client calls only configurable VITE_API_URL (default gateway 8080).

- Registration supports customer/driver, login uses returned user and token. Session storage persists within a tab; expiration timer/401 clears session. Sensitive authentication tokens are not passed in URL. This is a demo approach; hardened deployment should use secure auth architecture and CSP.
- Customer: estimate real backend fare, confirm booking, view paginated history, pending manual match retry, eligible cancellation, status timeline and live tracking.
- Driver: create profile (demo verification), toggle available/offline, list assigned bookings, accept/reject, advance allowed statuses, start/stop simulated GPS while in transit. Simulation route defaults to Sathy/Coimbatore demo coordinates; can edit them.
- Map: latest coordinates, last update, observed path; WebSocket through gateway, fallback five-second history polling, reconnect on transient socket errors. No real navigation or distance API.
- Buttons are guarded while operations are running; do not retry booking creation automatically. If network response is lost, refresh history before resubmitting.
- User-friendly error messages and empty states, refresh controls and pagination. Status updates poll every 7–10 seconds.
- Dev: npm ci, npm run dev. Build: npm run build. Unit: npm test. Use Node 22.16+ / npm, Node 24 used for validation. Optional mocked browser flow test: python -m pip install playwright; python -m playwright install chromium; npm ci; from project root python infrastructure/scripts/ui_mock_m08.py. Full real smoke script separate; mocks never bundled in the app.

## Technical Interview Cheat Sheet

| Module | Question | Answer |
|---|---|---|
| M08.01 | Why TypeScript? | Static types catch mismatched API contracts and component props before runtime. |
| M08.02 | Why Tailwind with a design system? | Utility tooling plus shared colors, spacing and components keeps layouts consistent. |
| M08.03 | What is a responsive layout? | Grid and breakpoints adapt to mobile and desktop sizes. |
| M08.04 | Why use POST login/register? | Provide the credential payload in a request body and create authenticated state. |
| M08.05 | Why sessionStorage? | Per-tab persistence; clear on logout/expiry. Not immune to XSS. |
| M08.06 | What are controlled fields? | React state is the source of truth for an input value. |
| M08.07 | Why estimate server-side? | One authoritative fare formula and validation; UI cannot set the actual fare. |
| M08.08 | Why hide invalid driver actions? | Better UX; backend must still enforce authorization and valid transitions. |
| M08.09 | Why pagination? | Limits network/data rendering cost; backend uses deterministic ordering. |
| M08.10 | WebSocket vs polling? | WebSocket receives live events over persistent connection; polling recovers history and fallback updates. |
| M08.11 | How are fetch errors handled? | Parse status/messages, timeout requests, show retry guidance and clear expired session. |
| M08.12 | What is E2E testing? | Exercise a complete user flow across frontend, gateway and services; browser mocks test UI separately. |
