package com.expert.inventory.identity.infrastructure;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed JWT configuration bound from {@code security.jwt.*} in application.yaml.
 *
 * @param secret      base64-encoded HMAC-SHA secret key (>= 256 bits when decoded)
 * @param issuer      the value placed into the {@code iss} claim
 * @param expiration  access token lifetime in milliseconds
 */
@Validated
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        @NotBlank String secret,
        @NotBlank String issuer,
        @Positive long expiration
) {
}

