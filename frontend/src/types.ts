export type Role = 'CUSTOMER' | 'DRIVER'
export type Vehicle = 'CAR' | 'BIKE'
export type Status = 'PENDING' | 'DRIVER_ASSIGNED' | 'ACCEPTED' | 'PICKED_UP' | 'IN_TRANSIT' | 'DELIVERED' | 'CANCELLED'
export type User = {id:number;name:string;email:string;phone:string;role:Role}
export type Session = {token:string;tokenType:string;expiresIn:number;user:User;expiresAt:number}
export type Booking = {id:number;customerId:number;driverId:number|null;pickupLocation:string;dropLocation:string;vehicleType:Vehicle;distanceKm:number;estimatedFare:number;status:Status;createdAt:string;updatedAt:string}
export type BookingPage = {content:Booking[];page:number;size:number;totalElements:number;totalPages:number}
export type Driver = {id:number;userId:number;licenseNumber:string;availability:'OFFLINE'|'AVAILABLE'|'RESERVED'|'BUSY';verificationStatus:string;activeBookingId:number|null}
export type Location = {id:number;bookingId:number;latitude:number;longitude:number;recordedAt:string;simulated:boolean}
export type Fare = {estimatedFare:number;distanceKm:number;ratePerKm:number;baseFare:number;currency:string}
export const statusLabel=(status:string)=>status.replaceAll('_',' ').toLowerCase().replace(/^./,c=>c.toUpperCase())
export const canCancel=(status:Status)=>['PENDING','DRIVER_ASSIGNED','ACCEPTED'].includes(status)
export const nextStatus=(status:Status):Status|undefined=>({ACCEPTED:'PICKED_UP',PICKED_UP:'IN_TRANSIT',IN_TRANSIT:'DELIVERED'} as Partial<Record<Status,Status>>)[status]
export const money=(amount:number)=>new Intl.NumberFormat('en-IN',{style:'currency',currency:'INR',maximumFractionDigits:2}).format(amount)
export const validCoordinates=(lat:number,lon:number)=>Number.isFinite(lat)&&Number.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180
