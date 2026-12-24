package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    @Test
    void constructorStoresAccountFieldsAndOwnsTimestamps() {
        Instant before = Instant.now();

        User user = new User("reviewer", "reviewer@example.test", "encoded-hash", UserRole.ADMIN, false);

        Instant after = Instant.now();
        assertThat(user.getId()).isNull();
        assertThat(user.getUsername()).isEqualTo("reviewer");
        assertThat(user.getEmail()).isEqualTo("reviewer@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.isEnabled()).isFalse();
        assertThat(user.getCreatedAt()).isBetween(before, after);
        assertThat(user.getUpdatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void rolesAreAccountRolesNotTicketRoles() {
        assertThat(UserRole.values()).containsExactly(UserRole.USER, UserRole.ADMIN);
    }
}
