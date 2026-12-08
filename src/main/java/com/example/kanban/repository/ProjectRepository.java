package com.example.kanban.repository;

import com.example.kanban.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {

    @Query("SELECT p FROM Project p ORDER BY LOWER(p.name), p.name")
    List<Project> findAllOrderedByName();
}
