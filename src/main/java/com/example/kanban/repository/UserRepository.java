package com.example.kanban.repository;

import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Account persistence. Writes are used by registration, profile updates, admin status/role changes, and the
 * initial-admin bootstrap. The credential projection is the only way to read {@code password_hash}; it stays
 * inside repository/config/service code and never reaches a DTO, controller, or template (ADR-0024).
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("SELECT u FROM User u ORDER BY LOWER(u.username), u.username")
    List<User> findAllOrderedByUsername();

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(UserRole role);

    long countByRoleAndEnabledTrue(UserRole role);

    /**
     * Locks every active user with the given role so concurrent status/role changes serialize on the same
     * rows. Used before the last-active-administrator guard so two admins cannot both pass the count check at
     * once and leave zero active administrators.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.role = :role AND u.enabled = true")
    List<User> findActiveByRoleForUpdate(@Param("role") UserRole role);

    @Query("""
           SELECT u.id AS id, u.username AS username, u.email AS email,
                  u.passwordHash AS passwordHash, u.role AS role, u.enabled AS enabled
           FROM User u
           WHERE LOWER(u.username) = LOWER(:login) OR LOWER(u.email) = LOWER(:login)
           """)
    Optional<UserCredentials> findCredentialsByLogin(@Param("login") String login);

    @Query("""
           SELECT u.id AS id, u.username AS username, u.email AS email,
                  u.passwordHash AS passwordHash, u.role AS role, u.enabled AS enabled
           FROM User u
           WHERE u.id = :id
           """)
    Optional<UserCredentials> findCredentialsById(@Param("id") UUID id);

    @Query("SELECT u.id FROM User u WHERE u.passwordHash = '!'")
    List<UUID> findLegacyLocalAccountIds();

    /**
     * Narrow authentication view carrying the encoded hash. It is not a DTO and must not leave persistence,
     * authentication, or password-change code.
     */
    interface UserCredentials {

        UUID getId();

        String getUsername();

        String getEmail();

        String getPasswordHash();

        UserRole getRole();

        boolean isEnabled();
    }
}
