package com.wepick.tracking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Date;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final SecretKey key;
    private final String issuer;
    private final byte[] internalSecret;

    public JwtAuthenticationFilter(String jwtSecret, String issuer, String internalSecret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        this.issuer = issuer;
        if (internalSecret.length() < 32)
            throw new IllegalArgumentException("WEPICK_INTERNAL_SECRET must have at least 32 characters");
        this.internalSecret = internalSecret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (path.startsWith("/internal/")) {
            String supplied = request.getHeader("X-WePick-Internal-Secret");
            if (supplied != null && MessageDigest.isEqual(internalSecret, supplied.getBytes(StandardCharsets.UTF_8))) {
                authenticate("internal-service", "INTERNAL");
            }
        } else {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                try {
                    var jwt = Jwts.parser().verifyWith(key).requireIssuer(issuer).build()
                            .parseSignedClaims(header.substring(7));
                    Claims claims = jwt.getPayload();
                    Long userId = claims.get("userId", Long.class);
                    String role = claims.get("role", String.class);
                    Date expiration = claims.getExpiration();
                    if ("HS256".equals(jwt.getHeader().getAlgorithm()) && userId != null && userId > 0
                            && claims.getSubject() != null && expiration != null && expiration.after(new Date())
                            && ("CUSTOMER".equals(role) || "DRIVER".equals(role))) {
                        authenticate(new AuthenticatedUser(userId, role), role);
                    }
                } catch (JwtException | IllegalArgumentException ex) {
                    SecurityContextHolder.clearContext();
                }
            }
        }
        chain.doFilter(request, response);
    }

    private void authenticate(Object principal, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }
}
