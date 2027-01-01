package com.wepick.tracking;
import com.wepick.tracking.client.BookingClient;
import com.wepick.tracking.dto.*;
import com.wepick.tracking.entity.TrackingLocation;
import com.wepick.tracking.repository.TrackingRepository;
import com.wepick.tracking.security.AuthenticatedUser;
import com.wepick.tracking.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TrackingSimulationTest {
    final SimulationRequest route=new SimulationRequest(new LocationRequest(10.,70.),new LocationRequest(12.,74.),3);
    final AuthenticatedUser actor=new AuthenticatedUser(2,"DRIVER");
    @Test void interpolationIncludesEndpoints(){
        assertEquals(route.start(),RouteInterpolation.point(route,0));
        assertEquals(new LocationRequest(11.,72.),RouteInterpolation.point(route,1));
        assertEquals(route.end(),RouteInterpolation.point(route,2));
        assertThrows(IllegalArgumentException.class,()->RouteInterpolation.point(route,3));
    }
    @Test void simulateStopsOnDeliveryAndPreventsDuplicateStart(){
        List<TrackingLocation> points=new ArrayList<>();
        TrackingRepository repo=(TrackingRepository)Proxy.newProxyInstance(getClass().getClassLoader(),new Class<?>[]{TrackingRepository.class},(proxy,method,args)->{
            if(!method.getName().equals("saveAndFlush"))throw new UnsupportedOperationException(method.getName());
            var point=(TrackingLocation)args[0];points.add(point);return point;
        });
        String[] status={"IN_TRANSIT"};
        BookingClient client=new BookingClient("http://localhost:8082"){
            @Override public Booking requireParticipant(long id,String bearer){return new Booking(id,1,2L,status[0]);}
        };
        TrackingService tracking=new TrackingService(repo,client);
        tracking.start(42,"Bearer test",actor,route);
        assertEquals(1,points.size());
        assertThrows(ResponseStatusException.class,()->tracking.start(42,"Bearer test",actor,route));
        tracking.tick();
        assertEquals(2,points.size());
        status[0]="DELIVERED";tracking.tick();
        assertEquals(2,points.size());
        assertThrows(ResponseStatusException.class,()->tracking.ingest(42,"Bearer test",actor,route.end()));
        status[0]="IN_TRANSIT";tracking.tick();
        assertEquals(2,points.size(),"Stopped job cannot resume without explicit command");
        tracking.start(42,"Bearer test",actor,route);tracking.tick();tracking.tick();tracking.tick();
        assertEquals(5,points.size());assertEquals(12.,points.getLast().getLatitude());assertTrue(points.getLast().isSimulated());
    }
}
