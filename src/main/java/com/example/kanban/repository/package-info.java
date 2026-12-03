/**
 * Spring Data JPA repositories and JPQL queries.
 *
 * <p>This is the only layer that queries the database. Task lookups are always scoped by project id; there
 * is no global task lookup available to services.
 */
package com.example.kanban.repository;
