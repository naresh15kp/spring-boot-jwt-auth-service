package com.expert.inventory.identity.infrastructure;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Issues and validates compact JWS access tokens using HMAC-SHA via JJWT.
 *
 * <p>Standard claims populated:
 * <ul>
 *   <li>{@code sub} – username</li>
 *   <li>{@code iat} – issued-at instant</li>
 *   <li>{@code exp} – expiration instant</li>
 *   <li>{@code iss} – configured issuer</li>
 *   <li>{@code roles} – list of granted authorities</li>
 * </ul>
 */
@Slf4j
@Service
public class JwtService {

    private static final String ROLES_CLAIM = "roles";

    private final SecretKey signingKey;
    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /** Generates a signed JWT for the given authenticated user. */
    public String generateToken(UserDetails userDetails) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusMillis(properties.expiration());

        List<String> authorities = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .toList();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .issuer(properties.issuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claims(Map.of(ROLES_CLAIM, authorities))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /** Returns the username (subject) carried by a valid token, or empty when invalid. */
    public Optional<String> extractUsername(String token) {
        return parse(token).map(Claims::getSubject);
    }

    /** True when the token is well-formed, signed with the configured key, and not expired. */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        return parse(token)
                .filter(claims -> claims.getSubject().equals(userDetails.getUsername()))
                .filter(claims -> claims.getExpiration().toInstant().isAfter(Instant.now()))
                .isPresent();
    }

    public long getExpirationMillis() {
        return properties.expiration();
    }

    private Optional<Claims> parse(String token) {
        try {
            return Optional.of(
                    Jwts.parser()
                            .verifyWith(signingKey)
                            .requireIssuer(properties.issuer())
                            .build()
                            .parseSignedClaims(token)
                            .getPayload()
            );
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejected JWT: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}

