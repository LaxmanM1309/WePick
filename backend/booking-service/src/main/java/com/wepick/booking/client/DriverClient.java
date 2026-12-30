package com.wepick.booking.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;

@Component
public class DriverClient {
    public record ReserveRequest(long bookingId, UUID reservationKey, Long excludedDriverId) {}
    public record Reservation(Long driverId) {}
    public record ReleaseRequest(UUID reservationKey) {}
    public record AvailabilityRequest(long bookingId, UUID reservationKey, String availability) {}

    private final RestClient client;

    public DriverClient(@Value("${wepick.driver.base-url}") String baseUrl,
                        @Value("${wepick.internal.secret}") String secret) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(3));
        client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader("X-WePick-Internal-Secret", secret).build();
    }

    /** 204 means no eligible driver; a transport failure is not the same thing. */
    public Optional<Long> reserve(long bookingId, UUID reservationKey, Long excludedDriverId) {
        try {
            var result = client.post().uri("/internal/drivers/reserve")
                    .body(new ReserveRequest(bookingId, reservationKey, excludedDriverId)).retrieve()
                    .toEntity(Reservation.class);
            if (result.getStatusCode().value() == 204) return Optional.empty();
            Reservation body = result.getBody();
            if (body == null || body.driverId() == null || body.driverId() <= 0)
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Invalid reservation response; retry assignment");
            return Optional.of(body.driverId());
        } catch (RestClientException ex) {
            throw unavailable(ex);
        }
    }

    public void accept(long bookingId, UUID reservationKey, long driverId) {
        try {
            client.patch().uri("/internal/drivers/{id}/availability", driverId)
                    .body(new AvailabilityRequest(bookingId, reservationKey, "BUSY")).retrieve().toBodilessEntity();
        } catch (RestClientException ex) { throw unavailable(ex); }
    }

    public void release(long bookingId, UUID reservationKey) {
        try {
            client.post().uri("/internal/drivers/reservations/{id}/release", bookingId)
                    .body(new ReleaseRequest(reservationKey)).retrieve().toBodilessEntity();
        } catch (RestClientException ex) { throw unavailable(ex); }
    }

    private ResponseStatusException unavailable(RestClientException ex) {
        if (ex instanceof RestClientResponseException response && response.getStatusCode().value() == 409)
            return new ResponseStatusException(HttpStatus.CONFLICT, "Driver reservation conflict; refresh and retry", ex);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Driver service unavailable; retry the operation", ex);
    }
}
