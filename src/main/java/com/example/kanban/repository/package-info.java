/**
 * Spring Data JPA repositories and JPQL queries.
 *
 * <p>This is the only layer that queries the database. Project lookups are accessible-scoped (owner, explicit
 * {@code project_members}, or global {@code ADMIN}) and task/workflow-state lookups are project-scoped; there
 * is no global task lookup available to services. {@code UserRepository} supports account writes for
 * {@code AccountService} and the initial-admin bootstrap; its {@code UserCredentials} projection is the only
 * way to read {@code password_hash} and stays inside persistence, authentication, and password-change code
 * (ADR-0024, ADR-0026, ADR-0027).
 */
package com.example.kanban.repository;
