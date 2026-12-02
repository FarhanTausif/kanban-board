---
name: Persistence and Flyway
description: PostgreSQL schema for projects and tasks, Flyway migrations, JPA entities, project-scoped JPQL, priority and position rules, and layered repository design.
---

# Persistence and Flyway

## Schema (V1)

`V1__create_projects_and_tasks.sql` is the first migration. There is no earlier version.

```sql
CREATE TABLE projects (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_project_name_not_blank CHECK (btrim(name) <> '')
);

CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    state VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    position INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_tasks_project
        FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT,
    CONSTRAINT chk_task_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT chk_task_state
        CHECK (state IN ('BACKLOG', 'IN_PROGRESS', 'REVIEW', 'DONE')),
    CONSTRAINT chk_task_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_task_position CHECK (position >= 0)
);

CREATE INDEX idx_tasks_project_state_position
    ON tasks (project_id, state, position);
```

- `ON DELETE RESTRICT` is intentional. The service deletes tasks before the project.
- No `UNIQUE (project_id, state, position)`; append-to-end plus future reorder allows gaps.
- Positions are per `(project_id, state)`, never global.
- Store enums as strings. Ordinals are forbidden.
- Keep `position NOT NULL DEFAULT 0`; the service always supplies a real position.

## Migration rules

- Location: `src/main/resources/db/migration`.
- Naming: `V<n>__<snake_case_description>.sql`.
- Never edit an applied migration; add `V2__...`.
- No Hibernate schema generation. `ddl-auto: validate` only.
- Add or update the migration before the entity mapping; otherwise startup validation fails.
- `kanban_db` already has an empty `flyway_schema_history`, so V1 applies normally on the next start.
- Destructive resets are local-only. Never script them against shared databases.

## JPA entities (`model`)

- `Project` and `Task` are JPA entities in `com.example.kanban.model`; they are data carriers only.
  No business logic in entities.
- `Task` stores `project_id` as a `UUID` field, **not** `@ManyToOne`. No association in the MVP.
- Enums use `@Enumerated(EnumType.STRING)` on `state` and `priority`.
- UUIDs are generated in the service layer (`UUID.randomUUID()`), never `@GeneratedValue`.
- `Instant` maps to `TIMESTAMPTZ`; set `spring.jpa.properties.hibernate.jdbc.time_zone: UTC`.

```java
@Entity
@Table(name = "projects")
public class Project {
    @Id @Column(columnDefinition = "UUID") private UUID id;
    @Column(nullable = false, length = 120) private String name;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    // getters/setters
}

@Entity
@Table(name = "tasks")
public class Task {
    @Id @Column(columnDefinition = "UUID") private UUID id;
    @Column(nullable = false, columnDefinition = "UUID") private UUID projectId;
    @Column(nullable = false, length = 150) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING) private WorkflowState state;
    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING) private Priority priority;
    @Column(nullable = false) private int position;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false) private Instant updatedAt;
    // getters/setters
}
```

## Spring Data repositories (`repository`)

Repositories extend `JpaRepository` and live in `com.example.kanban.repository`. All task lookups are
scoped by `projectId`.

```java
@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID> {

    Optional<Project> findById(UUID id);

    boolean existsById(UUID id);

    void deleteById(UUID id);

    @Query("SELECT p FROM Project p ORDER BY LOWER(p.name), p.name")
    List<Project> findAllOrderedByName();
}

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByProjectIdAndId(UUID projectId, UUID taskId);

    @Query("""
            SELECT t FROM Task t
            WHERE t.projectId = :projectId
            ORDER BY t.position ASC
            """)
    List<Task> findAllForProject(@Param("projectId") UUID projectId);

    @Query("""
            SELECT COALESCE(MAX(t.position), -1) + 1
            FROM Task t
            WHERE t.projectId = :projectId AND t.state = :state
            """)
    int nextPosition(@Param("projectId") UUID projectId,
                     @Param("state") WorkflowState state);

    @Query("""
            SELECT t.projectId AS projectId, COUNT(t) AS total
            FROM Task t
            GROUP BY t.projectId
            """)
    List<ProjectTaskCount> countByProject();

    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.projectId = :projectId")
    void deleteByProjectId(@Param("projectId") UUID projectId);

    interface ProjectTaskCount {
        UUID getProjectId();
        long getTotal();
    }
}
```

Derived queries are fine for equality: `findByProjectIdAndId`, `deleteById`, `existsById`. Use explicit JPQL
for ordering, aggregation, and max position. No native SQL without a documented PostgreSQL-specific reason.
No queries in service or controller.

## Enum and priority rules

- `@Enumerated(EnumType.STRING)` on `state` and `priority`; `VARCHAR(30)` / `VARCHAR(20)`.
- Both DB check constraints mirror Java enums. Changing either requires:
  enum constant + new migration replacing the check + consistency test + API response.
- Priority is required. Default to `MEDIUM` at the service/controller level; the DB default is also `MEDIUM`.
- Persistence tests assert:
  - every enum name is accepted;
  - an unknown state/priority is rejected by the constraint;
  - the constraint definition matches the enum (no extra/missing values).

## Positions and JPQL

Positions are per project and state:

- Create: `nextPosition(projectId, BACKLOG)`.
- Move to another state: `nextPosition(projectId, targetState)`.
- Move to the same state: no-op; do not consume a position.
- Delete: leave a gap; do not reindex.
- Reorder: deferred; define dense vs sparse and locking in an ADR when added.

## Transactions and concurrency

- `@Transactional` on service methods; the repository participates in the service transaction.
- Project deletion: `deleteByProjectId(projectId)` then `deleteById(projectId)` in one `@Transactional`
  service method. The bulk delete does not load task entities; the FK still protects direct SQL.
- Optimistic locking is deferred.
- MVP is last-write-wins.

## Testing

- Testcontainers (tagged) is the clean-slate option; the local `kanban_test` profile is the default.
- Assert: project save/load, task save/load, FK rejection for an unknown project, cascade delete behavior,
  enum/priority persistence, per-project position ordering, `nextPosition` isolation, counts, constraint
  rejection for a negative position.
- Never point tests at `kanban_db`.

## Review checklist

- [ ] Schema change is a Flyway migration.
- [ ] `ddl-auto` remains `validate`.
- [ ] Entities live in `model` and never leak to controller.
- [ ] `Task` uses a UUID project id, not a JPA association.
- [ ] Enums are strings; both check constraints match their enums (tests).
- [ ] Positions are scoped by project and state; `nextPosition` takes both.
- [ ] Counts use one grouped query.
- [ ] Project deletion deletes tasks first, then the project.
- [ ] JPQL reads naturally; no native SQL without a reason.
- [ ] `Instant`/`TIMESTAMPTZ` only.
