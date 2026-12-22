/**
 * The JPA entity model: {@code Project}, {@code WorkflowState}, {@code Task}, {@code User}, and the
 * {@code Priority}, {@code TaskType}, and {@code UserRole} enums.
 *
 * <p>Entities are data carriers with Jakarta Persistence annotations and simple state helpers only. They
 * contain no business logic and never import Spring MVC, Thymeleaf, Jackson, or another application layer.
 * {@code User} never exposes its password hash through a getter (ADR-0024).
 */
package com.example.kanban.model;
