package com.wepick.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Set;

@Component
@Order(-90)
class GatewayAuthFilter implements WebFilter {
    private final SecretKey key;
    private final String issuer;
    GatewayAuthFilter(@Value("${wepick.jwt.secret}") String secret,
                      @Value("${wepick.jwt.issuer}") String issuer) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.issuer = issuer;
    }
    boolean valid(String header) {
        if (header == null || !header.startsWith("Bearer ")) return false;
        try {
            var jwt = Jwts.parser().verifyWith(key).requireIssuer(issuer).build().parseSignedClaims(header.substring(7));
            var claims = jwt.getPayload();
            Long id = claims.get("userId", Long.class);
            return "HS256".equals(jwt.getHeader().getAlgorithm()) && id != null && id > 0 &&
                claims.getSubject() != null && claims.getExpiration() != null &&
                claims.getExpiration().after(new Date()) && Set.of("CUSTOMER", "DRIVER").contains(claims.get("role", String.class));
        } catch (JwtException | IllegalArgumentException | NullPointerException ex) { return false; }
    }
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        var request = exchange.getRequest();
        String path = request.getURI().getRawPath();
        // Reject encoded paths and traversal before route matching; browser APIs use plain ASCII paths.
        if (path.contains("%") || path.contains("..") || path.contains("//") || path.contains("\\") || path.contains(";"))
            return error(exchange, HttpStatus.BAD_REQUEST, "Invalid path");
        if (path.startsWith("/internal") || path.contains("/internal/"))
            return error(exchange, HttpStatus.NOT_FOUND, "Not found");
        boolean isPublic = (HttpMethod.POST.equals(request.getMethod()) &&
                Set.of("/api/users/register", "/api/users/login").contains(path))
            || (HttpMethod.GET.equals(request.getMethod()) &&
                Set.of("/actuator/health", "/api/users/health", "/api/bookings/health",
                    "/api/drivers/health", "/api/tracking/health", "/ws/tracking").contains(path));
        if (!isPublic && !valid(request.getHeaders().getFirst("Authorization")))
            return error(exchange, HttpStatus.UNAUTHORIZED, "Authentication required");
        // Internal credentials are never forwarded from public clients.
        return chain.filter(exchange.mutate().request(request.mutate().headers(h -> h.remove("X-WePick-Internal-Secret")).build()).build());
    }
    static Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(
            ("{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8))));
    }
}
