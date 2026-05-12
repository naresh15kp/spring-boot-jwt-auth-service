package com.expert.inventory.identity.infrastructure;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test for {@link JwtService} — no Spring context, no DB.
 */
class JwtServiceTest {

    // 32-byte secret encoded as base64 (HS256 minimum length)
    private static final String SECRET =
            "ZGV2LXNlY3JldC1mb3ItdW5pdC10ZXN0cy1tdXN0LWJlLTI1Ni1iaXRzIQ==";

    private JwtService jwtService;
    private UserDetails alice;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(SECRET, "test-issuer", 60_000);
        jwtService = new JwtService(props);

        alice = User.builder()
                .username("alice")
                .password("ignored")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_USER")))
                .build();
    }

    @Test
    @DisplayName("token round-trip exposes the subject")
    void roundTripSubject() {
        String token = jwtService.generateToken(alice);

        Optional<String> subject = jwtService.extractUsername(token);

        assertThat(subject).contains("alice");
    }

    @Test
    @DisplayName("isTokenValid returns true for a freshly issued token")
    void freshTokenIsValid() {
        String token = jwtService.generateToken(alice);
        assertThat(jwtService.isTokenValid(token, alice)).isTrue();
    }

    @Test
    @DisplayName("isTokenValid returns false when the subject does not match")
    void wrongSubjectIsRejected() {
        String token = jwtService.generateToken(alice);

        UserDetails bob = User.builder().username("bob").password("x").authorities("ROLE_USER").build();

        assertThat(jwtService.isTokenValid(token, bob)).isFalse();
    }

    @Test
    @DisplayName("a tampered signature is rejected")
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken(alice);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThat(jwtService.extractUsername(tampered)).isEmpty();
        assertThat(jwtService.isTokenValid(tampered, alice)).isFalse();
    }

    @Test
    @DisplayName("a token signed with a different key is rejected")
    void foreignKeyTokenIsRejected() {
        JwtProperties otherProps = new JwtProperties(
                "b3RoZXItc2VjcmV0LWZvci11bml0LXRlc3RzLW11c3QtYmUtMjU2LWJpdHMh",
                "test-issuer", 60_000);
        JwtService otherIssuer = new JwtService(otherProps);

        String foreign = otherIssuer.generateToken(alice);

        assertThat(jwtService.isTokenValid(foreign, alice)).isFalse();
    }
}

