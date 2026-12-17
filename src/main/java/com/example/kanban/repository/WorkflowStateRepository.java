package com.example.kanban.repository;

import com.example.kanban.model.WorkflowState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Workflow-state access is always project-scoped (ADR-0019); there is deliberately no global lookup.
 */
public interface WorkflowStateRepository extends JpaRepository<WorkflowState, UUID> {

    List<WorkflowState> findByProjectIdOrderByPositionAsc(UUID projectId);

    Optional<WorkflowState> findByProjectIdAndId(UUID projectId, UUID id);

    Optional<WorkflowState> findByProjectIdAndNameIgnoreCase(UUID projectId, String name);

    boolean existsByProjectIdAndNameIgnoreCase(UUID projectId, String name);

    @Modifying
    @Transactional
    @Query("DELETE FROM WorkflowState s WHERE s.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") UUID projectId);
}
