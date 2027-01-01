"""Mocked browser end-to-end: python -m pip install playwright; python -m playwright install chromium. Run from repo root."""
import json, os, subprocess, time
from playwright.sync_api import sync_playwright
from pathlib import Path
root=Path.cwd()
(root/'frontend'/'dist').mkdir(exist_ok=True)
server=subprocess.Popen(['npm.cmd' if os.name=='nt' else 'npm','run','dev','--','--host','127.0.0.1'],cwd=root/'frontend',stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
try:
 time.sleep(4)
 with sync_playwright() as p:
  browser=p.chromium.launch(executable_path=os.getenv('CHROMIUM_EXECUTABLE') or None,headless=True,args=['--no-sandbox'])
  page=browser.new_page(viewport={'width':1440,'height':1000})
  errors=[]
  page.on('pageerror',lambda err: errors.append(str(err)))
  booking={'id':42,'customerId':1,'driverId':2,'pickupLocation':'Sathy','dropLocation':'Coimbatore','vehicleType':'CAR','distanceKm':50,'estimatedFare':900,'status':'DRIVER_ASSIGNED','createdAt':'2026-12-31T00:00:00Z','updatedAt':'2026-12-31T00:00:00Z'}
  rows=[];profile={};role='CUSTOMER'
  def route(r):
   url=r.request.url.split('8080')[-1].split('?')[0];m=r.request.method
   headers={'Access-Control-Allow-Origin':'http://127.0.0.1:5173','Access-Control-Allow-Headers':'Authorization, Content-Type','Access-Control-Allow-Methods':'GET, POST, PATCH, OPTIONS'}
   if m=='OPTIONS':r.fulfill(status=200,headers=headers,body='');return
   status=200
   if url=='/api/users/login':
    email=r.request.post_data_json['email']; current='DRIVER' if 'driver' in email else 'CUSTOMER'
    result={'token':'test-token','tokenType':'Bearer','expiresIn':3600,'user':{'id':2 if current=='DRIVER' else 1,'name':'Demo Driver' if current=='DRIVER' else 'Laxman','email':email,'phone':'9000000000','role':current}}
   elif url=='/api/bookings/estimate':result={'estimatedFare':900,'distanceKm':50,'ratePerKm':12,'baseFare':300,'currency':'INR'}
   elif url=='/api/bookings' and m=='POST':rows.append(booking.copy());result=rows[0];status=201
   elif url in ['/api/bookings/my','/api/bookings/assigned']:result={'content':rows,'page':0,'size':10,'totalElements':len(rows),'totalPages':1 if rows else 0}
   elif url=='/api/drivers/me':result=profile.copy() if profile else {'message':'Profile not found'};status=200 if profile else 404
   elif url=='/api/drivers/profile':profile.update({'id':1,'userId':2,'licenseNumber':'DEMO123','availability':'OFFLINE','verificationStatus':'VERIFIED','activeBookingId':None});result=profile;status=201
   elif url=='/api/drivers/availability':profile['availability']=r.request.post_data_json['availability'];result=profile
   elif url=='/api/bookings/42/accept':rows[0]['status']='ACCEPTED';result=rows[0]
   elif url=='/api/bookings/42/status':rows[0]['status']=r.request.post_data_json['status'];result=rows[0]
   elif url=='/api/bookings/42':result=rows[0]
   elif url=='/api/tracking/42/history':result=[{'id':1,'bookingId':42,'latitude':11.50,'longitude':77.24,'recordedAt':'2026-12-31T00:00:00Z','simulated':True},{'id':2,'bookingId':42,'latitude':11.21,'longitude':76.99,'recordedAt':'2026-12-31T00:00:02Z','simulated':True}]
   elif url=='/api/tracking/42/simulate':r.fulfill(status=202,headers=headers,body='');return
   else:result={'message':'Unexpected mock '+url};status=404
   r.fulfill(status=status,headers=headers,content_type='application/json',body=json.dumps(result))
  page.route('http://localhost:8080/**',route)
  def mock_ws(ws):
   def message(text):
    assert text=='42 test-token', 'WebSocket subscription must authenticate in first frame'
    ws.send(json.dumps({'type':'subscribed'}))
    ws.send(json.dumps({'type':'location','id':3,'bookingId':42,'latitude':11.1,'longitude':76.98,'recordedAt':'2026-12-31T00:00:04Z','simulated':True}))
   ws.on_message(message)
  page.route_web_socket('ws://localhost:8080/ws/tracking',mock_ws)
  page.goto('http://127.0.0.1:5173/')
  page.screenshot(path=str(root/'frontend'/'dist'/'ui-landing.png'),full_page=True)
  page.get_by_role('button',name='Sign in',exact=True).click()
  page.get_by_label('Email address').fill('customer@example.test')
  page.get_by_label('Password').fill('password123')
  page.get_by_role('button',name='Sign in',exact=True).click()
  page.get_by_role('heading',name='Plan a relocation').wait_for()
  page.get_by_label('Pickup location').fill('Sathy')
  page.get_by_label('Drop-off location').fill('Coimbatore')
  page.get_by_label('Distance (km)').fill('50')
  page.get_by_role('button',name='Estimate fare').click()
  page.get_by_text('Estimated fare',exact=True).wait_for()
  page.get_by_role('button',name='Confirm booking').click()
  page.get_by_text('Sathy → Coimbatore',exact=True).wait_for()
  page.screenshot(path=str(root/'frontend'/'dist'/'ui-customer.png'),full_page=True)
  page.get_by_title('Sign out').click()
  page.get_by_label('Email address').fill('driver@example.test')
  page.get_by_label('Password').fill('password123')
  page.get_by_role('button',name='Sign in',exact=True).click()
  page.get_by_label('Driving license number').fill('DEMO123')
  page.get_by_role('button',name='Create driver profile').click()
  page.get_by_role('button',name='Go available').click()
  page.get_by_text('Sathy → Coimbatore',exact=True).click()
  page.get_by_role('button',name='Accept trip').click()
  page.get_by_role('button',name='Mark picked up').click()
  page.get_by_role('button',name='Start transit').click()
  page.get_by_role('heading',name='Vehicle tracking').wait_for()
  page.get_by_text('Live',exact=True).wait_for()
  page.get_by_text('11.10000',exact=True).wait_for()
  page.get_by_role('button',name='Start demo GPS').click()
  page.get_by_text('Simulation started:',exact=False).wait_for()
  page.screenshot(path=str(root/'frontend'/'dist'/'ui-driver.png'),full_page=True)
  page.get_by_role('button',name='Mark delivered').click()
  page.get_by_text('Delivered',exact=True).first.wait_for()
  page.set_viewport_size({'width':390,'height':844})
  page.screenshot(path=str(root/'frontend'/'dist'/'ui-mobile.png'),full_page=True)
  assert page.evaluate('document.documentElement.scrollWidth <= innerWidth'), 'horizontal overflow'
  assert not errors, errors
  print('PASS: mocked gateway browser customer/driver workflow, fare, simulation controls, delivery, mobile overflow')
  browser.close()
finally:server.terminate()
