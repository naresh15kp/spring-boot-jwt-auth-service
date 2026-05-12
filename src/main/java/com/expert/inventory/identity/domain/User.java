package com.expert.inventory.identity.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * The {@code User} aggregate root.
 *
 * <p>State transitions are exposed as <em>intention-revealing methods</em>
 * (e.g. {@link #disable()}, {@link #lock()}, {@link #grantRole(Role)}) instead
 * of public setters. This protects the aggregate's invariants and keeps the
 * ubiquitous language inside the domain model.
 */
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_email", columnList = "email", unique = true),
        @Index(name = "idx_users_username", columnList = "username", unique = true)
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    /** BCrypt-hashed password. Never stored in plaintext, never logged. */
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "account_non_locked", nullable = false)
    private boolean accountNonLocked = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @ManyToMany(fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    /**
     * Factory for newly-registering a user. The password must already be hashed —
     * the domain refuses to handle plaintext credentials.
     */
    public static User register(String username, String email, String passwordHash, Role initialRole) {
        Objects.requireNonNull(username,     "username");
        Objects.requireNonNull(email,        "email");
        Objects.requireNonNull(passwordHash, "passwordHash");
        Objects.requireNonNull(initialRole,  "initialRole");

        User user = new User();
        user.username = username;
        user.email = email;
        user.passwordHash = passwordHash;
        user.roles.add(initialRole);
        return user;
    }

    public void grantRole(Role role) {
        this.roles.add(Objects.requireNonNull(role));
    }

    public void revokeRole(Role role) {
        this.roles.remove(role);
    }

    public void changeEmail(String newEmail) {
        if (newEmail == null || newEmail.isBlank()) {
            throw new IllegalArgumentException("email must not be blank");
        }
        this.email = newEmail;
    }

    public void changePassword(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new IllegalArgumentException("password hash must not be blank");
        }
        this.passwordHash = newPasswordHash;
    }

    public void disable() { this.enabled = false; }
    public void enable()  { this.enabled = true;  }
    public void lock()    { this.accountNonLocked = false; }
    public void unlock()  { this.accountNonLocked = true;  }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return id != null && Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}

