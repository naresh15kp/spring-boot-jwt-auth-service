package com.expert.inventory.identity.domain;

/** Thrown when attempting to register a user whose username or email is already in use. */
public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}

