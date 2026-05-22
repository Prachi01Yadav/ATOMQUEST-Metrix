package com.atomquest.portal.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

/**
 * Mirrors FastAPI {@code app.core.security} JWT helpers (python-jose / HS256).
 * Payload shape: {@code sub}, {@code role}, {@code type}, {@code exp}.
 */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final AtomQuestProperties properties;

    public String createAccessToken(UUID userId, String role) {
        Instant expiry = Instant.now().plus(
                properties.getJwt().getAccessTokenExpirationMinutes(), ChronoUnit.MINUTES);
        return buildToken(userId, role, TYPE_ACCESS, expiry);
    }

    public String createRefreshToken(UUID userId, String role) {
        Instant expiry = Instant.now().plus(
                properties.getJwt().getRefreshTokenExpirationDays(), ChronoUnit.DAYS);
        return buildToken(userId, role, TYPE_REFRESH, expiry);
    }

    public Claims decodeToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException | MalformedJwtException | SignatureException | IllegalArgumentException ex) {
            throw new InvalidJwtTokenException("Invalid token", ex);
        }
    }

    public boolean isAccessToken(Claims claims) {
        return TYPE_ACCESS.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public boolean isRefreshToken(Claims claims) {
        return TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public UUID getUserId(Claims claims) {
        String subject = claims.getSubject();
        if (subject == null || subject.isBlank()) {
            throw new InvalidJwtTokenException("Invalid token");
        }
        return UUID.fromString(subject);
    }

    public String getRole(Claims claims) {
        return claims.get(CLAIM_ROLE, String.class);
    }

    private String buildToken(UUID userId, String role, String type, Instant expiry) {
        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_ROLE, role)
                .claim(CLAIM_TYPE, type)
                .expiration(Date.from(expiry))
                .signWith(signingKey())
                .compact();
    }

    private SecretKey signingKey() {
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.isBlank()) {
            secret = properties.getSecretKey();
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
