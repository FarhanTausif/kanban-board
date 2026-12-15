package com.example.kanban.repository;

import com.example.kanban.model.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Read-only access to the user directory. It deliberately does not extend a CRUD repository: the MVP has no
 * user-management path (ADR-0021), so save and delete are not exposed at all.
 */
public interface UserRepository extends Repository<User, UUID> {

    Optional<User> findById(UUID id);

    boolean existsById(UUID id);

    @Query("SELECT u FROM User u ORDER BY LOWER(u.username), u.username")
    List<User> findAllOrderedByUsername();
}
