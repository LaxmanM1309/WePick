package com.wepick.tracking.service;

import com.wepick.tracking.client.BookingClient;
import com.wepick.tracking.dto.*;
import com.wepick.tracking.entity.TrackingLocation;
import com.wepick.tracking.repository.TrackingRepository;
import com.wepick.tracking.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TrackingService {
    private final TrackingRepository repo;
    private final BookingClient bookings;
    private final Map<Long, Simulation> simulations=new ConcurrentHashMap<>();
    private static final int MAX_SIMULATIONS=20;
    private record Simulation(String bearer, long driverId, SimulationRequest route, int next) {}
    public TrackingService(TrackingRepository repo,BookingClient bookings){this.repo=repo;this.bookings=bookings;}

    private BookingClient.Booking requireDriver(long id,String bearer,long driverId){
        var booking=bookings.requireParticipant(id,bearer);
        if(!Objects.equals(booking.driverId(),driverId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found");
        if(!"IN_TRANSIT".equals(booking.status()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Booking must be IN_TRANSIT");
        return booking;
    }
    public synchronized LocationResponse ingest(long id, String bearer, AuthenticatedUser actor, LocationRequest location) {
        requireDriver(id,bearer,actor.userId());
        if(simulations.containsKey(id))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Stop simulation before manual updates");
        return store(id,location,false);
    }
    private void validate(LocationRequest location){
        if(!Double.isFinite(location.latitude()) || !Double.isFinite(location.longitude()) ||
           Math.abs(location.latitude())>90 || Math.abs(location.longitude())>180)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Coordinates out of range");
    }
    private LocationResponse store(long id,LocationRequest location,boolean simulated){
        validate(location);
        return LocationResponse.from(repo.saveAndFlush(new TrackingLocation(id,location.latitude(),location.longitude(),simulated)));
    }
    public Optional<LocationResponse> latest(long id,String bearer) {
        bookings.requireParticipant(id,bearer);
        return repo.findFirstByBookingIdOrderByIdDesc(id).map(LocationResponse::from);
    }
    public List<LocationResponse> history(long id,String bearer,int page,int size){
        bookings.requireParticipant(id,bearer);
        if(page<0 || size<1 || size>100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid page or size");
        return repo.findByBookingIdOrderByIdDesc(id,PageRequest.of(page,size)).stream().map(LocationResponse::from).toList();
    }
    public synchronized void start(long id,String bearer,AuthenticatedUser actor,SimulationRequest route){
        requireDriver(id,bearer,actor.userId());
        if(simulations.containsKey(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Simulation already running");
        if(simulations.size()>=MAX_SIMULATIONS) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Simulation capacity reached");
        validate(route.start()); validate(route.end());
        store(id,RouteInterpolation.point(route,0),true);
        simulations.put(id,new Simulation(bearer,actor.userId(),route,1));
    }
    public synchronized void stop(long id,String bearer,AuthenticatedUser actor){
        var booking=bookings.requireParticipant(id,bearer);
        if(!Objects.equals(booking.driverId(),actor.userId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found");
        simulations.remove(id);
    }
    @Scheduled(fixedDelayString="${wepick.simulation.interval-ms:2000}")
    public void tick(){
        // Revalidate ownership and IN_TRANSIT on every tick; no data on expired/revoked access.
        for(var item:simulations.entrySet()) advance(item.getKey(),item.getValue());
    }
    private synchronized void advance(long id,Simulation session){
        if(simulations.get(id)!=session) return;
        try {
            requireDriver(id,session.bearer(),session.driverId());
            store(id,RouteInterpolation.point(session.route(),session.next()),true);
            int next=session.next()+1;
            if(next>=session.route().steps()) simulations.remove(id);
            else simulations.put(id,new Simulation(session.bearer(),session.driverId(),session.route(),next));
        } catch(RuntimeException ex){simulations.remove(id);}
    }
}
