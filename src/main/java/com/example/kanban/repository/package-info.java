/**
 * Spring Data JPA repositories and JPQL queries.
 *
 * <p>This is the only layer that queries the database. Task lookups are always scoped by project id; there
 * is no global task lookup available to services. {@code UserRepository} is read-only: it declares lookups
 * only and exposes no save or delete operation (ADR-0021).
 */
package com.example.kanban.repository;
