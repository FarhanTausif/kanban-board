package com.example.kanban.application.port.out;

import com.example.kanban.domain.model.Project;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage for projects. Implemented by the persistence adapter; never used from an inbound adapter.
 */
public interface ProjectRepository {

    Project save(Project project);

    Optional<Project> findById(UUID id);

    /** All projects ordered by {@code LOWER(name), name}. */
    List<Project> findAllOrderedByName();

    boolean existsById(UUID id);

    void deleteById(UUID id);
}
