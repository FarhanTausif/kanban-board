package com.example.kanban.repository;

import com.example.kanban.model.Project;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Project access is always owner-scoped for reads and writes so another user's project is indistinguishable
 * from a missing one (ADR-0026). Prefix uniqueness remains global across all projects.
 */
public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("""
           SELECT p FROM Project p
           WHERE p.ownerId = :ownerId
           ORDER BY LOWER(p.name), p.name
           """)
    List<Project> findOrderedByOwner(@Param("ownerId") UUID ownerId);

    Optional<Project> findByOwnerIdAndId(UUID ownerId, UUID id);

    boolean existsByOwnerIdAndId(UUID ownerId, UUID id);

    boolean existsByProjectPrefix(String projectPrefix);

    /**
     * Locks the owner's project row so ticket allocation and per-column position changes are serialized per
     * project (ADR-0020, ADR-0023, ADR-0026). Must be called inside a transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Project p WHERE p.id = :projectId AND p.ownerId = :ownerId")
    Optional<Project> findByIdAndOwnerIdForUpdate(@Param("projectId") UUID projectId,
                                                  @Param("ownerId") UUID ownerId);

    /**
     * One-time transition used when the first admin is provisioned: adopts projects owned by the disabled
     * legacy local account so existing development boards remain reachable under strict ownership.
     */
    @Modifying
    @Transactional
    @Query("UPDATE Project p SET p.ownerId = :newOwnerId WHERE p.ownerId IN :legacyOwnerIds")
    int reassignOwner(@Param("legacyOwnerIds") Collection<UUID> legacyOwnerIds,
                      @Param("newOwnerId") UUID newOwnerId);
}
