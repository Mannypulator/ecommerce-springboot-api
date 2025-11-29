package com.ecommerce.userservice.infrastructure.util;

import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class JwtUtil {
    @Value("${app.jwtsecret:myDefaultSecretKeyMustBeAtLeast256BitsLongAndSecure}")
    private String jwtSecret;

    @Value("${app.jwtExpirationMs:86400000}")
    private int jwtExpirationMs;

    public String generateToken(Long userId, String email) {
        log.info("Generating JWT token for user ID: {}", userId);

        try {
            Algorithm algorithm = Algorithm.HMAC256(jwtSecret);
            return JWT.create()
                    .withSubject(email)
                    .withClaim("userId", userId)
                    .withIssuedAt(new Date())
                    .withExpiresAt(new Date(System.currentTimeMillis() + jwtExpirationMs))
                    .sign(algorithm);
        } catch (Exception e) {
            log.error("Error generating JWT token: ", e);
            throw new RuntimeException("Error generating JWT token", e);
        }
    }

    public DecodedJWT validateToken(String token) {
        log.info("Validating JWT token");

        try {
            Algorithm algorithm = Algorithm.HMAC256(jwtSecret);
            DecodedJWT jwt = JWT.require(algorithm)
                    .build()
                    .verify(token);
            return jwt;

        } catch (Exception e) {
            log.error("Invalid JWT token: {}", e.getMessage());
            throw new JWTVerificationException("Invalid token", e);
        }
    }

    // Extract user ID from a validated JWT token
    public Long getUserIdFromToken(String token) {
        DecodedJWT jwt = validateToken(token);
        return jwt.getClaim("userId").asLong();
    }

    // Extract email from a validated JWT token
    public String getEmailFromToken(String token) {
        DecodedJWT jwt = validateToken(token);
        return jwt.getSubject(); // Subject is the email
    }

}
