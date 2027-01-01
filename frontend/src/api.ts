import type {Session} from './types'
export const API=(import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/,'')
export class ApiError extends Error {constructor(public status:number,message:string){super(message)}}
export async function api<T>(path:string, session?:Session|null, method='GET', body?:unknown):Promise<T>{
  const headers:Record<string,string>={}
  if(session)headers.Authorization='Bearer '+session.token
  if(body!==undefined)headers['Content-Type']='application/json'
  let response:Response
  try{
    response=await fetch(API+path,{method,headers,body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(18000)})
  }catch{throw new ApiError(0,'Could not reach WePick. Check that the gateway and services are running.')}
  if(!response.ok){
    let msg='Request failed ('+response.status+')'
    try{const data=await response.json();msg=data.message||data.error||msg;if(data.errors&&Object.keys(data.errors).length)msg+=': '+Object.values(data.errors).join(', ')}catch{/* not JSON */}
    if(response.status===401&&session)window.dispatchEvent(new Event('wepick-session-expired'))
    throw new ApiError(response.status,msg)
  }
  if(response.status===204 || response.status===202 || response.headers.get('content-length')==='0')return undefined as T
  const text=await response.text()
  return text?JSON.parse(text) as T:undefined as T
}
export const socketUrl=()=>API.replace(/^http/,'ws')+'/ws/tracking'
export function getSession():Session|null{
  try{const value=JSON.parse(sessionStorage.getItem('wepick-session')||'null') as Session|null
      return value?.token && value.user && value.expiresAt>Date.now()?value:null}catch{return null}
}
export function saveSession(session:Session|null){
  if(session)sessionStorage.setItem('wepick-session',JSON.stringify(session))
  else sessionStorage.removeItem('wepick-session')
}
