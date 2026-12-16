package com.jobtrackr.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import java.util.Date;


@Component
public class JwtService {
    @Value("${jwt.secret}") private String secret;
    @Value("${jwt.expiration}") private Long expiration;

    public String generateToken(Long userId) {
        return Jwts.builder()
                .subject(String.valueOf(userId))       // payload's main claim
                .issuedAt(new Date())                  // created-at timestamp
                .expiration(new Date(System.currentTimeMillis() + expiration))  // now + 24h
                .signWith(getKey(), Jwts.SIG.HS256)    // the signature (the "mohar")
                .compact();                            // → final token string
    }

    public Long parseUserId(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getKey())          // "verify this with OUR secret"
                .build()
                .parseSignedClaims(token)      // checks signature AND expiry
                .getPayload();                 // → the payload (as Claims)
        return Long.parseLong(claims.getSubject());   // "3" → 3
    }

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
