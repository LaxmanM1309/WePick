package com.wepick.driver;

import com.wepick.driver.dto.ReservationResponse;
import com.wepick.driver.enums.DriverAvailability;
import com.wepick.driver.repository.DriverRepository;
import com.wepick.driver.repository.ReservationAttemptRepository;
import com.wepick.driver.service.DriverService;
import com.wepick.driver.service.ReservationService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;
import static com.wepick.driver.TestHttpSupport.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:drivertest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "wepick.jwt.secret=" + JWT_SECRET, "wepick.jwt.issuer=wepick-user-service",
        "wepick.internal.secret=" + INTERNAL, "wepick.driver.demo-auto-verify=true"
})
class DriverApiTest {
    @LocalServerPort int port;
    @Autowired DriverRepository repository;
    @Autowired ReservationAttemptRepository attempts;
    @Autowired DriverService profiles;
    @Autowired ReservationService reservations;
    private final String driver = jwt(201, "DRIVER");
    private final String customer = jwt(101, "CUSTOMER");

    @BeforeEach void cleanup() { repository.deleteAll(); attempts.deleteAll(); }

    HttpResponse<String> request(String method, String path, String token, String body) throws Exception {
        return send(port, method, "/api/drivers" + path, token, null, body);
    }
    HttpResponse<String> internal(String method, String path, String secret, String body) throws Exception {
        return send(port, method, "/internal/drivers" + path, null, secret, body);
    }
    void ready(long userId, String license) {
        profiles.createProfile(userId, license);
        profiles.changeAvailability(userId, DriverAvailability.AVAILABLE);
    }
    @Test void profileSecurityAndAvailability() throws Exception {
        assertThat(request("GET", "/me", null, null).statusCode()).isEqualTo(401);
        String body = "{\"licenseNumber\":\"TN 01-TEST1234\"}";
        assertThat(request("POST", "/profile", customer, body).statusCode()).isEqualTo(403);
        var profile = request("POST", "/profile", driver, body);
        assertThat(profile.statusCode()).withFailMessage(profile.body()).isEqualTo(201);
        assertThat(profile.body()).contains("\"verificationStatus\":\"VERIFIED\"", "\"availability\":\"OFFLINE\"");
        assertThat(request("POST", "/profile", driver, body).statusCode()).isEqualTo(409);
        assertThat(request("PATCH", "/availability", driver, "{\"availability\":\"BUSY\"}").statusCode()).isEqualTo(400);
        var available = request("PATCH", "/availability", driver, "{\"availability\":\"AVAILABLE\"}");
        assertThat(available.statusCode()).isEqualTo(200);
        assertThat(available.body()).contains("\"availability\":\"AVAILABLE\"");
    }
    @Test void internalEndpointsRequireSecretAndAreIdempotent() throws Exception {
        ready(201, "TEST201");
        String body = "{\"bookingId\":501,\"reservationKey\":\"" + key(501) + "\"}";
        assertThat(internal("POST", "/reserve", null, body).statusCode()).isEqualTo(401);
        assertThat(send(port,"POST","/internal/drivers/reserve",driver,null,body).statusCode()).isEqualTo(401);
        var reservation = internal("POST", "/reserve", INTERNAL, body);
        assertThat(reservation.statusCode()).withFailMessage(reservation.body()).isEqualTo(200);
        assertThat(reservation.body()).contains("\"driverId\":201");
        assertThat(internal("POST", "/reserve", INTERNAL, body).body()).isEqualTo(reservation.body());
        assertThat(internal("POST", "/reserve", INTERNAL, "{\"bookingId\":502,\"reservationKey\":\"" + key(502) + "\"}").statusCode()).isEqualTo(204);
        assertThat(request("PATCH", "/availability", driver, "{\"availability\":\"OFFLINE\"}").statusCode()).isEqualTo(409);
        assertThat(internal("PATCH", "/201/availability", INTERNAL, "{\"bookingId\":501,\"reservationKey\":\"" + key(501) + "\",\"availability\":\"BUSY\"}").statusCode()).isEqualTo(204);
        assertThat(profiles.getProfile(201).availability()).isEqualTo(DriverAvailability.BUSY);
        assertThat(internal("POST", "/reservations/501/release", INTERNAL, "{\"reservationKey\":\"" + key(501) + "\"}").statusCode()).isEqualTo(204);
        assertThat(internal("POST", "/reservations/501/release", INTERNAL, "{\"reservationKey\":\"" + key(501) + "\"}").statusCode()).isEqualTo(204);
        assertThat(profiles.getProfile(201).availability()).isEqualTo(DriverAvailability.AVAILABLE);
        assertThat(reservations.reserve(503, key(503), null)).isPresent();
        reservations.release(501, key(501));
        assertThat(profiles.getProfile(201).activeBookingId()).isEqualTo(503);
    }
    @Test void concurrentBookingsCannotReserveSameDriver() throws Exception {
        ready(201, "TEST201");
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Optional<ReservationResponse>> a = () -> {start.await(); return reservations.reserve(601, key(601), null);};
            Callable<Optional<ReservationResponse>> b = () -> {start.await(); return reservations.reserve(602, key(602), null);};
            var one = pool.submit(a); var two = pool.submit(b);
            start.countDown();
            int winners = (one.get(10, TimeUnit.SECONDS).isPresent() ? 1 : 0)
                    + (two.get(10, TimeUnit.SECONDS).isPresent() ? 1 : 0);
            assertThat(winners).isEqualTo(1);
            assertThat(profiles.getProfile(201).availability()).isEqualTo(DriverAvailability.RESERVED);
        }
    }
    @Test void lateReserveAndStaleReleaseAreHarmless() {
        ready(201, "TEST201");
        reservations.release(901, key(901));
        assertThat(reservations.reserve(901, key(901), null)).isEmpty();
        assertThat(reservations.reserve(901, key(902), null)).isPresent();
        reservations.release(901, key(901));
        assertThat(profiles.getProfile(201).activeBookingId()).isEqualTo(901);
    }
    private static UUID key(long n) { return new UUID(0, n); }

    @Test void driverMatchingExcludesRejectedDriver() {
        ready(201, "TEST201"); ready(202, "TEST202");
        assertThat(reservations.reserve(701, key(701), 201L).orElseThrow().driverId()).isEqualTo(202);
        assertThat(profiles.getProfile(201).availability()).isEqualTo(DriverAvailability.AVAILABLE);
    }
}
