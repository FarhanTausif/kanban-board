/**
 * Business operations and the transaction boundary.
 *
 * <p>{@code ProjectService}, {@code TaskService}, and {@code UserService} accept request DTOs, apply the
 * workflow rules, call repositories, and return response DTOs. Entities never leave this layer.
 * {@code CurrentUserProvider} supplies the project owner without exposing it to request DTOs.
 * {@code UserService} is a read-only directory (ADR-0021). Services use constructor injection and
 * {@code @Transactional} methods; they never import Spring MVC, Thymeleaf, or Jackson.
 */
package com.example.kanban.service;
