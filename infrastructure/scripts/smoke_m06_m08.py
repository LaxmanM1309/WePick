"""Real gateway + five services smoke test. Use isolated local databases.
Requires Python 3.11+ and pip install websockets for the WebSocket assertions.
"""
import asyncio
import json
import os
from smoke_m04_m05 import call, account, profile
import smoke_m04_m05 as previous

BASE = os.getenv("WEPICK_GATEWAY_URL", "http://localhost:8080").rstrip("/")
previous.USER = previous.BOOKING = previous.DRIVER = BASE

async def socket_check(booking_id, customer, outsider, driver):
    import websockets
    ws = BASE.replace("http://", "ws://").replace("https://", "wss://") + "/ws/tracking"
    async with websockets.connect(ws, open_timeout=8) as denied:
        await denied.send(f"{booking_id} {outsider}")
        try:
            await asyncio.wait_for(denied.recv(), 10)
            raise AssertionError("Outsider received WebSocket data")
        except websockets.exceptions.ConnectionClosed as ex:
            assert ex.code == 1008
    async with websockets.connect(ws, open_timeout=8) as allowed:
        await allowed.send(f"{booking_id} {customer}")
        assert json.loads(await asyncio.wait_for(allowed.recv(), 10))["type"] == "subscribed"
        call(BASE, f"/api/tracking/{booking_id}/simulate", "POST", driver, {
            "start":{"latitude":11.5,"longitude":77.24},
            "end":{"latitude":11.0168,"longitude":76.9558}, "steps":4
        }, 202)
        first = json.loads(await asyncio.wait_for(allowed.recv(), 15))
        assert first["type"] == "location" and first["simulated"] and first["bookingId"] == booking_id
        second = json.loads(await asyncio.wait_for(allowed.recv(), 15))
        assert second["id"] > first["id"]

def main():
    assert call(BASE,"/actuator/health")["status"]=="UP"
    for service in ("users","bookings","drivers","tracking"):
        assert call(BASE,f"/api/{service}/health")["status"].upper()=="UP"
    cust, _=account("m08-customer","CUSTOMER")
    outsider, _=account("m08-outsider","CUSTOMER")
    driver, driver_id=account("m08-driver","DRIVER")
    profile(driver,"M8")
    call(BASE,"/api/bookings/my",expected=401)
    call(BASE,"/internal/drivers/reserve","POST",driver,{},404)
    estimate=call(BASE,"/api/bookings/estimate","POST",cust,{"vehicleType":"CAR","distanceKm":50})
    assert estimate["estimatedFare"]==900
    booking=call(BASE,"/api/bookings","POST",cust,{"pickupLocation":"Sathy","dropLocation":"Coimbatore","vehicleType":"CAR","distanceKm":50},201)
    assert booking["driverId"]==driver_id, "Use isolated DBs with one available driver"
    bid=booking["id"]
    b=f"/api/bookings/{bid}";t=f"/api/tracking/{bid}"
    assert call(BASE,b+"/accept","PATCH",driver)["status"]=="ACCEPTED"
    call(BASE,t+"/locations","POST",driver,{"latitude":11,"longitude":77},409)
    for status in ("PICKED_UP","IN_TRANSIT"):
        assert call(BASE,b+"/status","PATCH",driver,{"status":status})["status"]==status
    call(BASE,t+"/latest",token=outsider,expected=404)
    call(BASE,t+"/latest",token=cust,expected=204)
    asyncio.run(socket_check(bid,cust,outsider,driver))
    assert len(call(BASE,t+"/history",token=cust))>=2
    call(BASE,t+"/stop","POST",driver,expected=204)
    assert call(BASE,b+"/status","PATCH",driver,{"status":"DELIVERED"})["status"]=="DELIVERED"
    call(BASE,t+"/locations","POST",driver,{"latitude":11,"longitude":77},409)
    assert call(BASE,"/api/drivers/me",token=driver)["availability"]=="AVAILABLE"
    print("PASS: gateway auth, matching, booking lifecycle, tracking ownership, WebSocket stream and GPS history")
if __name__=="__main__": main()
