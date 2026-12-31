/**
 * Business operations and the transaction boundary.
 *
 * <p>{@code ProjectService}, {@code TaskService}, {@code ProjectMemberService}, {@code UserService}, and
 * {@code AccountService} accept request DTOs, apply the rules, call repositories, and return response DTOs.
 * Entities never leave this layer. {@code CurrentUserProvider} supplies the authenticated account id and role
 * for role-based, owner/member/ADMIN-scoped project and ticket access and ticket attribution
 * (ADR-0024, ADR-0026, ADR-0027); {@code SessionRevocation} expires sessions after account security changes.
 * {@code UserService} is the read-only ticket user directory; account registration and management live in
 * {@code AccountService}. Services use constructor injection and {@code @Transactional} methods; they never
 * import Spring MVC, Thymeleaf, or Jackson.
 */
package com.example.kanban.service;
