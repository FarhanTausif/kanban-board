package com.example.kanban.repository;

import com.example.kanban.model.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("SELECT p FROM Project p ORDER BY LOWER(p.name), p.name")
    List<Project> findAllOrderedByName();

    boolean existsByProjectPrefix(String projectPrefix);

    /**
     * Locks the project row so ticket allocation and per-column position changes are serialized per project
     * (ADR-0020, ADR-0023). Must be called inside a transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :projectId")
    Optional<Project> findByIdForUpdate(@Param("projectId") UUID projectId);
}
