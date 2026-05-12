package com.expert.inventory.identity.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.Objects;

/**
 * Role entity representing an authority granted to a {@link User}.
 * Persisted as a row in the {@code roles} table.
 */
@Entity
@Table(name = "roles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** e.g. {@code ROLE_USER}, {@code ROLE_ADMIN}. Stored uppercase, unique. */
    @Column(nullable = false, unique = true, length = 64)
    private String name;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Role role)) return false;
        return id != null && Objects.equals(id, role.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}

