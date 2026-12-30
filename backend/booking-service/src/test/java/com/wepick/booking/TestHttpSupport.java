package com.wepick.booking;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;

final class TestHttpSupport {
    // Synthetic credentials for H2 tests only; never used by the application defaults.
    static final String JWT_SECRET = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    static final String INTERNAL = "unit-test-only-internal-secret-123456";
    static String jwt(long id, String role) {
        return jwt(id, role, 300_000);
    }
    static String jwt(long id, String role, long lifetime) {
        var key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(JWT_SECRET));
        return Jwts.builder().subject("test-" + id + "@example.test").issuer("wepick-user-service")
                .claim("userId", id).claim("role", role).issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + lifetime))
                .signWith(key, Jwts.SIG.HS256).compact();
    }
    static HttpResponse<String> send(int port, String method, String path, String jwt, String secret, String body)
            throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15));
        if (jwt != null) request.header("Authorization", "Bearer " + jwt);
        if (secret != null) request.header("X-WePick-Internal-Secret", secret);
        if (body != null) request.header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
