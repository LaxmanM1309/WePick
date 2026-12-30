"""Run against isolated local test databases with User, Booking and Driver services up."""
import concurrent.futures
import json
import os
import secrets
import urllib.error
import urllib.request
import uuid

USER = os.getenv("WEPICK_USER_URL", "http://localhost:8081").rstrip("/")
BOOKING = os.getenv("WEPICK_BOOKING_URL", "http://localhost:8082").rstrip("/")
DRIVER = os.getenv("WEPICK_DRIVER_URL", "http://localhost:8083").rstrip("/")
SUFFIX = uuid.uuid4().hex[:12]
PASSWORD = secrets.token_urlsafe(18)
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def call(base, path, method="GET", token=None, body=None, expected=200):
    headers = {}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    request = urllib.request.Request(base + path, data=data, headers=headers, method=method)
    try:
        with OPENER.open(request, timeout=15) as response:
            code, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        code, raw = error.code, error.read()
    if code != expected:
        # Do not print login tokens or personal details on any response.
        raise AssertionError(f"{method} {path}: expected {expected}, got {code}")
    return json.loads(raw) if raw else None


def account(name, role):
    email = f"{name}-{SUFFIX}@example.test"
    call(USER, "/api/users/register", "POST", body={
        "name": "Demo " + name, "email": email, "password": PASSWORD, "phone": "9000000000", "role": role
    }, expected=201)
    result = call(USER, "/api/users/login", "POST", body={"email": email, "password": PASSWORD})
    return result["token"], result["user"]["id"]


def profile(token, label):
    result = call(DRIVER, "/api/drivers/profile", "POST", token, {"licenseNumber": "DEMO" + label + SUFFIX}, 201)
    assert result["verificationStatus"] == "VERIFIED" and result["availability"] == "OFFLINE"
    return call(DRIVER, "/api/drivers/availability", "PATCH", token, {"availability": "AVAILABLE"})


def main():
    for base in (USER, BOOKING, DRIVER):
        assert call(base, "/actuator/health")["status"] == "UP"
    print("PASS: all three service health checks")

    cust, cid = account("customer", "CUSTOMER")
    other, oid = account("other", "CUSTOMER")
    driver, did = account("driver", "DRIVER")
    assert profile(driver, "A")["userId"] == did
    print("PASS: register/login and verified driver profile")

    call(BOOKING, "/api/bookings/my", expected=401)
    call(DRIVER, "/api/drivers/me", token=cust, expected=403)
    call(DRIVER, "/internal/drivers/reserve", "POST", driver, {"bookingId": 999, "reservationKey": str(uuid.uuid4())}, 401)
    fare = call(BOOKING, "/api/bookings/estimate", "POST", cust, {"vehicleType": "CAR", "distanceKm": 50})
    assert fare["estimatedFare"] == 900 and fare["currency"] == "INR"
    call(BOOKING, "/api/bookings/estimate", "POST", cust, {"vehicleType": "CAR", "distanceKm": 0}, 400)
    print("PASS: JWT authentication, role checks, internal endpoint isolation, INR 900 fare")

    body = {"pickupLocation": "Sathy", "dropLocation": "Coimbatore", "vehicleType": "CAR", "distanceKm": 50}
    def make(token):
        return call(BOOKING, "/api/bookings", "POST", token, body, 201)
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        a, b = list(pool.map(make, (cust, other)))
    assert sorted([a["status"], b["status"]]) == ["DRIVER_ASSIGNED", "PENDING"], "Run against isolated databases with exactly one available driver"
    assigned, pending = (a, b) if a["status"] == "DRIVER_ASSIGNED" else (b, a)
    assert assigned["driverId"] == did and pending["driverId"] is None
    owner = cust if assigned["customerId"] == cid else other
    nonowner = other if owner == cust else cust
    pending_owner = nonowner
    booking_id = assigned["id"]
    p_id = pending["id"]
    base = f"/api/bookings/{booking_id}"
    assert call(BOOKING, base, token=owner)["id"] == booking_id
    call(BOOKING, base, token=nonowner, expected=404)
    assert any(x["id"] == booking_id for x in call(BOOKING, "/api/bookings/assigned", token=driver)["content"])
    assert call(DRIVER, "/api/drivers/me", token=driver)["availability"] == "RESERVED"
    print("PASS: two concurrent bookings, one reservation; ownership and driver list verified")

    assert call(BOOKING, base + "/accept", "PATCH", driver)["status"] == "ACCEPTED"
    assert call(BOOKING, base + "/accept", "PATCH", driver)["status"] == "ACCEPTED"
    assert call(DRIVER, "/api/drivers/me", token=driver)["availability"] == "BUSY"
    call(BOOKING, base + "/status", "PATCH", driver, {"status": "DELIVERED"}, 409)
    assert call(BOOKING, base + "/status", "PATCH", driver, {"status": "PICKED_UP"})["status"] == "PICKED_UP"
    call(BOOKING, base + "/cancel", "PATCH", owner, expected=409)
    for status in ("IN_TRANSIT", "DELIVERED"):
        assert call(BOOKING, base + "/status", "PATCH", driver, {"status": status})["status"] == status
    assert call(DRIVER, "/api/drivers/me", token=driver)["availability"] == "AVAILABLE"
    print("PASS: legal journey lifecycle, illegal-transition rejection and driver release")

    pbase = f"/api/bookings/{p_id}"
    assert call(BOOKING, pbase + "/assign", "POST", pending_owner)["driverId"] == did
    assert call(BOOKING, pbase + "/reject", "PATCH", driver)["status"] == "PENDING"
    assert call(BOOKING, pbase + "/assign", "POST", pending_owner)["status"] == "PENDING"
    driver2, did2 = account("driver2", "DRIVER")
    profile(driver2, "B")
    rec = call(BOOKING, pbase + "/assign", "POST", pending_owner)
    assert rec["driverId"] == did2 and rec["status"] == "DRIVER_ASSIGNED"
    assert call(BOOKING, pbase + "/cancel", "PATCH", pending_owner)["status"] == "CANCELLED"
    assert call(BOOKING, pbase + "/cancel", "PATCH", pending_owner)["status"] == "CANCELLED"
    assert call(DRIVER, "/api/drivers/me", token=driver2)["availability"] == "AVAILABLE"
    assert any(x["id"] == p_id for x in call(BOOKING, "/api/bookings/my", token=pending_owner)["content"])
    print("PASS: reassignment, rejection, excluded driver, cancellation, idempotent cancellation, history")

    # Leave our demo drivers OFFLINE to avoid influencing the next run.
    for token in (driver, driver2):
        call(DRIVER, "/api/drivers/availability", "PATCH", token, {"availability": "OFFLINE"})
    print("M04–M05 SMOKE PASSED")


if __name__ == "__main__":
    main()
