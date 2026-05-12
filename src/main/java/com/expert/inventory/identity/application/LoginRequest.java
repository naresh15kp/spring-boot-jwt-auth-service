package com.expert.inventory.identity.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Credentials used by the login endpoint. */
public record LoginRequest(

        @NotBlank
        @Size(max = 255)
        String usernameOrEmail,

        @NotBlank
        @Size(max = 100)
        String password
) {
}

