/**
 * The JPA entity model: {@code Project}, {@code Task}, {@code User}, and their enums.
 *
 * <p>Entities are data carriers with Jakarta Persistence annotations only. They contain no business logic
 * and never import Spring MVC, Thymeleaf, Jackson, or another application layer. {@code User} is read-only
 * over the security-groundwork table and never exposes its password hash (ADR-0021).
 */
package com.example.kanban.model;
