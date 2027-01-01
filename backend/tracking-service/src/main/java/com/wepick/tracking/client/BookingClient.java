package com.wepick.tracking.client;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class BookingClient {
    public record Booking(long id, long customerId, Long driverId, String status) {}
    private final RestClient client;
    public BookingClient(@Value("${wepick.booking.base-url}") String url) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(3));
        client=RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }
    /** Booking service authenticates the bearer token and checks participant ownership. Fail closed. */
    public Booking requireParticipant(long id,String bearer) {
        try {
            Booking b=client.get().uri("/api/bookings/{id}",id).header("Authorization",bearer).retrieve().body(Booking.class);
            if(b==null || b.id()!=id || b.status()==null) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Invalid booking response");
            return b;
        } catch(RestClientResponseException e) {
            if(e.getStatusCode().value()==401) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Session expired");
            if(e.getStatusCode().value()==403 || e.getStatusCode().value()==404)
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found");
            throw unavailable();
        } catch(RestClientException e) { throw unavailable(); }
    }
    private ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Booking service unavailable");}
}
