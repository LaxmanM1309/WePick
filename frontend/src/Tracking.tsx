import {useEffect,useRef,useState} from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import {api,socketUrl} from './api'
import {validCoordinates,type Booking,type Location,type Session} from './types'

function RouteMap({points}:{points:Location[]}){
  const [tileError,setTileError]=useState(false)
  const host=useRef<HTMLDivElement>(null), map=useRef<L.Map|null>(null), layer=useRef<L.LayerGroup|null>(null)
  useEffect(()=>{
    if(!host.current)return
    const m=L.map(host.current,{scrollWheelZoom:false}).setView([11.35,77.1],9)
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{attribution:'&copy; OpenStreetMap contributors',maxZoom:19}).on('tileerror',()=>setTileError(true)).addTo(m)
    const l=L.layerGroup().addTo(m);map.current=m;layer.current=l
    return()=>{m.remove();map.current=null;layer.current=null}
  },[])
  useEffect(()=>{
    if(!map.current||!layer.current)return
    const l=layer.current;l.clearLayers()
    const coords=points.filter(p=>validCoordinates(p.latitude,p.longitude)).map(p=>[p.latitude,p.longitude] as L.LatLngTuple)
    if(coords.length){
      L.polyline(coords,{color:'#146c54',weight:5}).addTo(l)
      L.circleMarker(coords[0],{radius:6,color:'#fff',fillColor:'#68776f',fillOpacity:1}).addTo(l)
      L.circleMarker(coords[coords.length-1],{radius:10,color:'#fff',weight:3,fillColor:'#146c54',fillOpacity:1}).bindTooltip('Latest position').addTo(l)
      if(coords.length>1)map.current.fitBounds(L.latLngBounds(coords),{padding:[38,38],maxZoom:13})
      else map.current.setView(coords[0],13)
    }
  },[points])
  return <><div aria-label="Simulated vehicle route map" ref={host} className="map"/>{tileError&&<p className="muted">Base map tiles unavailable; saved route coordinates are still displayed.</p>}</>
}

export function Tracking({booking,session}:{booking:Booking;session:Session}){
  const [points,setPoints]=useState<Location[]>([]),[state,setState]=useState('Connecting'),[error,setError]=useState('')
  const [coords,setCoords]=useState({startLat:'11.505',startLon:'77.24',endLat:'11.0168',endLon:'76.9558'}),[busy,setBusy]=useState(false)
  const [simInfo,setSimInfo]=useState('')
  const add=(p:Location)=>setPoints(old=>old.some(x=>x.id===p.id)?old:[...old,p].sort((a,b)=>a.id-b.id).slice(-100))
  useEffect(()=>{
    let stopped=false;let ws:WebSocket|undefined;let retry:ReturnType<typeof setTimeout>|undefined
    setPoints([]);setError('');setState('Connecting')
    const merge=(items:Location[])=>setPoints(old=>[...new Map([...old,...items].map(p=>[p.id,p])).values()].sort((a,b)=>a.id-b.id).slice(-100))
    async function load(){
      try{const result=await api<Location[]>('/api/tracking/'+booking.id+'/history?size=100',session);if(!stopped){merge(result);setError('')}}
      catch(e){if(!stopped)setError((e as Error).message)}
    }
    function connect(){
      if(stopped)return
      try{ws=new WebSocket(socketUrl());ws.onopen=()=>ws?.send(booking.id+' '+session.token)
      ws.onmessage=e=>{if(stopped)return;try{const msg=JSON.parse(e.data);if(msg.type==='subscribed')setState('Live');if(msg.type==='location'&&msg.bookingId===booking.id)add(msg)}catch{/* ignore invalid frames */}}
      ws.onclose=e=>{if(stopped)return;setState('Polling');if(e.code!==1008)retry=setTimeout(connect,4000)}
      ws.onerror=()=>{if(!stopped)setState('Polling')}
      }catch{setState('Polling')}
    }
    void load();connect();const timer=setInterval(load,5000)
    return()=>{stopped=true;clearInterval(timer);clearTimeout(retry);ws?.close()}
  },[booking.id,session])
  const latest=points.at(-1)
  async function simulate(stop=false){
    setBusy(true);setError('');setSimInfo('')
    try{
      const values=Object.values(coords);if(!stop&&values.some(v=>v.trim()===''))throw new Error('Enter all four coordinates.')
      const start={latitude:Number(coords.startLat),longitude:Number(coords.startLon)},end={latitude:Number(coords.endLat),longitude:Number(coords.endLon)}
      if(!stop&&(!validCoordinates(start.latitude,start.longitude)||!validCoordinates(end.latitude,end.longitude)))throw new Error('Coordinates must be within valid GPS ranges.')
      await api('/api/tracking/'+booking.id+(stop?'/stop':'/simulate'),session,'POST',stop?undefined:{start,end,steps:24})
      setSimInfo(stop?'Simulation stopped.':'Simulation started: 24 points along a straight-line demo route.')
    }catch(e){setError((e as Error).message)}finally{setBusy(false)}
  }
  return <section className="panel tracking-panel">
    <div className="section-head"><div><h2>Vehicle tracking</h2><p>Booking #{booking.id} · simulated location, not real GPS</p></div><span className={'live-tag '+(state==='Live'?'online':'')}>{state}</span></div>
    <RouteMap points={points}/>
    <div className="map-stats"><div><small>Latitude</small><strong>{latest?.latitude.toFixed(5)??'—'}</strong></div><div><small>Longitude</small><strong>{latest?.longitude.toFixed(5)??'—'}</strong></div><div><small>Last update</small><strong>{latest?new Date(latest.recordedAt).toLocaleTimeString():'Waiting for location'}</strong></div></div>
    {error&&<p role="alert" className="error">{error}</p>}{simInfo&&<p className="notice">{simInfo}</p>}
    {session.user.role==='DRIVER'&&booking.status==='IN_TRANSIT'&&<div className="simulation"><h3>Simulate a route</h3><p className="muted">Use demo Sathy → Coimbatore coordinates or change them. This does not calculate a road route.</p><div className="form-grid">{(Object.keys(coords) as (keyof typeof coords)[]).map(k=><label key={k}>{({startLat:'Start latitude',startLon:'Start longitude',endLat:'End latitude',endLon:'End longitude'})[k]}<input type="number" step="any" required value={coords[k]} onChange={e=>setCoords({...coords,[k]:e.target.value})}/></label>)}</div><div className="actions"><button className="primary" disabled={busy} onClick={()=>void simulate()}>Start demo GPS</button><button className="secondary" disabled={busy} onClick={()=>void simulate(true)}>Stop</button></div></div>}
  </section>
}
