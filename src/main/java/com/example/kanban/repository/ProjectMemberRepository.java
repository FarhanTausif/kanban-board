package com.example.kanban.repository;

import com.example.kanban.model.ProjectMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Project membership persistence. Membership rows are always resolved through a project id; there is no
 * global lookup by user for authorization decisions.
 */
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {

    boolean existsByProjectIdAndUserId(UUID projectId, UUID userId);

    Optional<ProjectMember> findByProjectIdAndUserId(UUID projectId, UUID userId);

    List<ProjectMember> findByProjectIdOrderByCreatedAtAscIdAsc(UUID projectId);

    @Modifying
    @Transactional
    @Query("DELETE FROM ProjectMember m WHERE m.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") UUID projectId);
}
