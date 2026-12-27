package com.wepick.user.security;

import com.wepick.user.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    @Value("${wepick.jwt.secret}")
    private String secret;

    @Value("${wepick.jwt.expiration}")
    private long expiration;

    @Value("${wepick.jwt.issuer}")
    private String issuer;

    public long getExpirationInSeconds() {
        return expiration / 1000;
    }

    // Generate signing key

    private SecretKey getSigningKey() {

        byte[] keyBytes = Decoders.BASE64.decode(secret);

        return Keys.hmacShaKeyFor(keyBytes);
    }

    // Generate JWT

    public String generateToken(User user) {

        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(user.getEmail())
                .issuer(issuer)
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiration))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    // Verify and extract claims

    public Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Extract email

    public String extractUsername(String token) {

        return extractAllClaims(token).getSubject();
    }

    // Validate token

    public boolean isTokenValid(
            String token, String username) {

        Claims claims = extractAllClaims(token);

        return username.equals(claims.getSubject())
                && claims.getExpiration() != null
                && claims.getExpiration().after(new Date());
    }
}