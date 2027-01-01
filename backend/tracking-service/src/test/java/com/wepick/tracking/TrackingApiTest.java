package com.wepick.tracking;

import com.wepick.tracking.client.BookingClient;
import com.wepick.tracking.repository.TrackingRepository;
import com.wepick.tracking.dto.*;
import com.wepick.tracking.service.RouteInterpolation;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.net.*;
import java.net.http.*;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "spring.datasource.url=jdbc:h2:mem:tracking;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa","spring.datasource.password=","spring.jpa.hibernate.ddl-auto=create-drop",
    "wepick.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    "wepick.internal.secret=test-only-internal-secret-123456789",
    "wepick.simulation.interval-ms=600000","wepick.socket.interval-ms=1000"
})
class TrackingApiTest {
    @LocalServerPort int port;
    @Autowired TrackingRepository repo;
    @MockitoBean BookingClient bookings;
    private static final String SECRET="AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private String customer,driver,other;
    String jwt(long id,String role){
        return Jwts.builder().subject("test"+id+"@example.test").issuer("wepick-user-service")
            .claim("userId",id).claim("role",role).expiration(new Date(System.currentTimeMillis()+60000))
            .signWith(Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET)),Jwts.SIG.HS256).compact();
    }
    @BeforeEach void setup(){
        repo.deleteAll();customer=jwt(1,"CUSTOMER");driver=jwt(2,"DRIVER");other=jwt(3,"CUSTOMER");
        var booking=new BookingClient.Booking(42,1,2L,"IN_TRANSIT");
        when(bookings.requireParticipant(42,"Bearer "+customer)).thenReturn(booking);
        when(bookings.requireParticipant(42,"Bearer "+driver)).thenReturn(booking);
        when(bookings.requireParticipant(42,"Bearer "+other)).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found"));
    }
    HttpResponse<String> call(String method,String path,String token,String json)throws Exception{
        var req=HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/tracking/42"+path));
        if(token!=null)req.header("Authorization","Bearer "+token);
        if(json!=null)req.header("Content-Type","application/json");
        return HttpClient.newHttpClient().send(req.method(method,json==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json)).build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test void ownershipValidationHistoryAndIngestion()throws Exception{
        assertThat(call("GET","/latest",null,null).statusCode()).isEqualTo(401);
        assertThat(call("GET","/latest",other,null).statusCode()).isEqualTo(404);
        assertThat(call("GET","/latest",customer,null).statusCode()).isEqualTo(204);
        assertThat(call("POST","/locations",customer,"{\"latitude\":11,\"longitude\":77}").statusCode()).isEqualTo(403);
        assertThat(call("POST","/locations",driver,"{\"latitude\":99,\"longitude\":77}").statusCode()).isEqualTo(400);
        assertThat(call("POST","/locations",driver,"{\"latitude\":11,\"longitude\":77}").statusCode()).isEqualTo(201);
        assertThat(call("GET","/latest",customer,null).body()).contains("\"latitude\":11.0");
        assertThat(call("GET","/history?size=1",customer,null).body()).contains("\"bookingId\":42");
        assertThat(call("GET","/history?size=101",customer,null).statusCode()).isEqualTo(400);
        when(bookings.requireParticipant(42,"Bearer "+driver)).thenReturn(new BookingClient.Booking(42,1,2L,"DELIVERED"));
        assertThat(call("POST","/locations",driver,"{\"latitude\":11,\"longitude\":77}").statusCode()).isEqualTo(409);
    }
    @Test void straightLineInterpolationContainsEndpoints(){
        var route=new SimulationRequest(new LocationRequest(10.,70.),new LocationRequest(12.,74.),3);
        assertThat(RouteInterpolation.point(route,0)).isEqualTo(route.start());
        assertThat(RouteInterpolation.point(route,1)).isEqualTo(new LocationRequest(11.,72.));
        assertThat(RouteInterpolation.point(route,2)).isEqualTo(route.end());
    }
}
