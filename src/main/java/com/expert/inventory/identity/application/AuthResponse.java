package com.expert.inventory.identity.application;

/**
 * Successful authentication response.
 *
 * @param accessToken JWT compact serialization
 * @param tokenType   always {@code "Bearer"}
 * @param expiresIn   token lifetime in seconds
 * @param username    authenticated principal
 */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String username
) {
}

