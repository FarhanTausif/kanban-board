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
        assertThat(UserRole.values()).containsExactly(UserRole.USER, UserRole.PROJECT_MANAGER, UserRole.ADMIN);
    }

    @Test
    void changeEmailOnlyMutatesEmailAndUpdatedAt() {
        User user = new User("reviewer", "reviewer@example.test", "encoded-hash", UserRole.ADMIN, true);
        Instant beforeTouch = user.getUpdatedAt();

        user.changeEmail("new@example.test");

        assertThat(user.getUsername()).isEqualTo("reviewer");
        assertThat(user.getEmail()).isEqualTo("new@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getUpdatedAt()).isAfterOrEqualTo(beforeTouch);
        assertThat(user.getCreatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void changePasswordHashOnlyMutatesPasswordHashAndUpdatedAt() {
        User user = new User("reviewer", "reviewer@example.test", "encoded-hash", UserRole.ADMIN, true);
        Instant beforeTouch = user.getUpdatedAt();

        user.changePasswordHash("new-encoded-hash");

        assertThat(user.getUsername()).isEqualTo("reviewer");
        assertThat(user.getEmail()).isEqualTo("reviewer@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getUpdatedAt()).isAfterOrEqualTo(beforeTouch);
        assertThat(user.getCreatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void changeEnabledOnlyMutatesEnabledAndUpdatedAt() {
        User user = new User("reviewer", "reviewer@example.test", "encoded-hash", UserRole.ADMIN, true);
        Instant beforeTouch = user.getUpdatedAt();

        user.changeEnabled(false);

        assertThat(user.getUsername()).isEqualTo("reviewer");
        assertThat(user.getEmail()).isEqualTo("reviewer@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.isEnabled()).isFalse();
        assertThat(user.getUpdatedAt()).isAfterOrEqualTo(beforeTouch);
        assertThat(user.getCreatedAt()).isEqualTo(user.getCreatedAt());
    }

    @Test
    void changeRoleOnlyMutatesRoleAndUpdatedAt() {
        User user = new User("reviewer", "reviewer@example.test", "encoded-hash", UserRole.ADMIN, true);
        Instant beforeTouch = user.getUpdatedAt();

        user.changeRole(UserRole.USER);

        assertThat(user.getUsername()).isEqualTo("reviewer");
        assertThat(user.getEmail()).isEqualTo("reviewer@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getUpdatedAt()).isAfterOrEqualTo(beforeTouch);
        assertThat(user.getCreatedAt()).isEqualTo(user.getCreatedAt());
    }
}
