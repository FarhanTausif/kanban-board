package com.example.kanban.repository;

import com.example.kanban.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Task access is always project-scoped; there is deliberately no global lookup by id.
 */
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByProjectIdAndId(UUID projectId, UUID id);

    boolean existsByProjectIdAndStateId(UUID projectId, UUID stateId);

    @Query("""
           SELECT t FROM Task t
           WHERE t.projectId = :projectId
           ORDER BY t.position ASC
           """)
    List<Task> findAllForProject(@Param("projectId") UUID projectId);

    @Query("""
           SELECT t FROM Task t
           WHERE t.projectId = :projectId AND t.stateId = :stateId
           ORDER BY t.position ASC, t.id ASC
           """)
    List<Task> findAllForProjectState(@Param("projectId") UUID projectId, @Param("stateId") UUID stateId);

    @Query("""
           SELECT COALESCE(MAX(t.position), -1) + 1
           FROM Task t
           WHERE t.projectId = :projectId AND t.stateId = :stateId
           """)
    int nextPosition(@Param("projectId") UUID projectId, @Param("stateId") UUID stateId);

    @Query("""
           SELECT t.projectId AS projectId, COUNT(t) AS total
           FROM Task t
           WHERE t.projectId IN (SELECT p.id FROM Project p WHERE p.ownerId = :ownerId)
           GROUP BY t.projectId
           """)
    List<ProjectTaskCount> countByProjectForOwner(@Param("ownerId") UUID ownerId);

    @Query("""
           SELECT t.projectId AS projectId, COUNT(t) AS total
           FROM Task t
           WHERE t.projectId IN :projectIds
           GROUP BY t.projectId
           """)
    List<ProjectTaskCount> countByProjectIds(@Param("projectIds") Collection<UUID> projectIds);

    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") UUID projectId);

    interface ProjectTaskCount {

        UUID getProjectId();

        long getTotal();
    }
}
