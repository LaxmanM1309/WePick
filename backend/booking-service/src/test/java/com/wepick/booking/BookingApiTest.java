package com.wepick.booking;

import com.wepick.booking.client.DriverClient;
import com.wepick.booking.repository.BookingRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static com.wepick.booking.TestHttpSupport.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:bookingtest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "wepick.jwt.secret=" + JWT_SECRET, "wepick.jwt.issuer=wepick-user-service",
        "wepick.internal.secret=" + INTERNAL, "wepick.driver.assignment-enabled=true"
})
class BookingApiTest {
    @LocalServerPort int port;
    @Autowired BookingRepository repository;
    @MockitoBean DriverClient driverClient;
    private final String customer = jwt(101, "CUSTOMER");
    private final String other = jwt(102, "CUSTOMER");
    private final String driver = jwt(201, "DRIVER");

    @BeforeEach void cleanup() { repository.deleteAll(); }

    HttpResponse<String> request(String method, String path, String token, String body) throws Exception {
        return send(port, method, "/api/bookings" + path, token, null, body);
    }
    HttpResponse<String> create() throws Exception {
        return request("POST", "", customer,
                """
                {"pickupLocation":"Sathy","dropLocation":"Coimbatore","vehicleType":"CAR","distanceKm":50}
                """);
    }
    long id(HttpResponse<String> response) {
        var match = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(response.body());
        assertThat(match.find()).withFailMessage(response.body()).isTrue();
        return Long.parseLong(match.group(1));
    }
    void status(HttpResponse<String> response, int code, String state) {
        assertThat(response.statusCode()).withFailMessage(response.body()).isEqualTo(code);
        assertThat(response.body()).contains("\"status\":\"" + state + "\"");
    }
    @Test void validationAuthenticationAndRoles() throws Exception {
        assertThat(request("GET", "/my", null, null).statusCode()).isEqualTo(401);
        assertThat(request("GET", "/my", jwt(101, "CUSTOMER", -1000), null).statusCode()).isEqualTo(401);
        assertThat(request("GET", "/my", driver, null).statusCode()).isEqualTo(403);
        assertThat(request("POST", "/estimate", customer, "{\"vehicleType\":\"CAR\",\"distanceKm\":-1}").statusCode()).isEqualTo(400);
        var fare = request("POST", "/estimate", customer, "{\"vehicleType\":\"CAR\",\"distanceKm\":50}");
        assertThat(fare.statusCode()).isEqualTo(200);
        assertThat(fare.body()).contains("\"estimatedFare\":900.00");
    }

    @Test void pendingBookingHistoryOwnershipAndCancellation() throws Exception {
        when(driverClient.reserve(anyLong(), any(UUID.class), isNull())).thenReturn(Optional.empty());
        var created = create();
        status(created, 201, "PENDING");
        long booking = id(created);
        assertThat(request("GET", "/" + booking, other, null).statusCode()).isEqualTo(404);
        assertThat(request("GET", "/my", customer, null).body()).contains("\"totalElements\":1");
        assertThat(request("GET", "/my", other, null).body()).contains("\"totalElements\":0");
        assertThat(request("GET", "/my?size=101", customer, null).statusCode()).isEqualTo(400);
        status(request("PATCH", "/" + booking + "/cancel", customer, null), 200, "CANCELLED");
        status(request("PATCH", "/" + booking + "/cancel", customer, null), 200, "CANCELLED");
        verify(driverClient, never()).release(eq(booking), any(UUID.class));
    }

    @Test void fullDriverJourneyAndInvalidTransitions() throws Exception {
        when(driverClient.reserve(anyLong(), any(UUID.class), isNull())).thenReturn(Optional.of(201L));
        var created = create(); status(created, 201, "DRIVER_ASSIGNED");
        long booking = id(created);
        var assigned = request("GET", "/assigned", driver, null);
        assertThat(assigned.statusCode()).isEqualTo(200);
        assertThat(assigned.body()).contains("\"totalElements\":1");
        assertThat(request("PATCH", "/" + booking + "/accept", jwt(999, "DRIVER"), null).statusCode()).isEqualTo(404);
        assertThat(request("PATCH", "/" + booking + "/accept", customer, null).statusCode()).isEqualTo(403);
        status(request("PATCH", "/" + booking + "/accept", driver, null), 200, "ACCEPTED");
        status(request("PATCH", "/" + booking + "/accept", driver, null), 200, "ACCEPTED");
        assertThat(request("PATCH", "/" + booking + "/status", driver, "{\"status\":\"DELIVERED\"}").statusCode()).isEqualTo(409);
        status(request("PATCH", "/" + booking + "/status", driver, "{\"status\":\"PICKED_UP\"}"), 200, "PICKED_UP");
        assertThat(request("PATCH", "/" + booking + "/cancel", customer, null).statusCode()).isEqualTo(409);
        status(request("PATCH", "/" + booking + "/status", driver, "{\"status\":\"IN_TRANSIT\"}"), 200, "IN_TRANSIT");
        status(request("PATCH", "/" + booking + "/status", driver, "{\"status\":\"DELIVERED\"}"), 200, "DELIVERED");
        verify(driverClient, times(1)).accept(eq(booking), any(UUID.class), eq(201L));
        verify(driverClient, times(1)).release(eq(booking), any(UUID.class));
    }

    @Test void rejectThenRetryExcludesPreviousDriver() throws Exception {
        when(driverClient.reserve(anyLong(), any(UUID.class), isNull())).thenReturn(Optional.of(201L));
        var created = create(); long booking = id(created);
        status(request("PATCH", "/" + booking + "/reject", driver, null), 200, "PENDING");
        status(request("PATCH", "/" + booking + "/reject", driver, null), 200, "PENDING");
        when(driverClient.reserve(eq(booking), any(UUID.class), eq(201L))).thenReturn(Optional.of(202L));
        var assigned = request("POST", "/" + booking + "/assign", customer, null);
        status(assigned, 200, "DRIVER_ASSIGNED");
        assertThat(assigned.body()).contains("\"driverId\":202");
        verify(driverClient).release(eq(booking), any(UUID.class));
    }

    @Test void reserveTimeoutPreservesBookingAndRetries() throws Exception {
        when(driverClient.reserve(anyLong(), any(UUID.class), isNull())).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Driver service unavailable"));
        var created = create(); status(created, 201, "PENDING");
        long booking = id(created);
        assertThat(repository.findById(booking).orElseThrow().isReservationPossible()).isTrue();
        when(driverClient.reserve(eq(booking), any(UUID.class), isNull())).thenReturn(Optional.of(201L));
        status(request("POST", "/" + booking + "/assign", customer, null), 200, "DRIVER_ASSIGNED");
        status(request("PATCH", "/" + booking + "/cancel", customer, null), 200, "CANCELLED");
        verify(driverClient).release(eq(booking), any(UUID.class));
    }
}
