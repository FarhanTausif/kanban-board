/**
 * Business operations and the transaction boundary.
 *
 * <p>{@code ProjectService}, {@code TaskService}, {@code UserService}, and {@code AccountService} accept
 * request DTOs, apply the rules, call repositories, and return response DTOs. Entities never leave this layer.
 * {@code CurrentUserProvider} supplies the authenticated account id for owner-scoped project/task access and
 * ticket attribution; {@code SessionRevocation} expires sessions after account security changes.
 * {@code UserService} is the read-only ticket user directory; account registration and management live in
 * {@code AccountService} (ADR-0024, ADR-0026). Services use constructor injection and {@code @Transactional}
 * methods; they never import Spring MVC, Thymeleaf, or Jackson.
 */
package com.example.kanban.service;
