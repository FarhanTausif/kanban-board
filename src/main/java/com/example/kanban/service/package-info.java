/**
 * Business operations and the transaction boundary.
 *
 * <p>{@code ProjectService} and {@code TaskService} accept request DTOs, apply the workflow rules, call
 * repositories, and return response DTOs. Entities never leave this layer. {@code CurrentUserProvider}
 * supplies the project owner without exposing it to request DTOs. Services use constructor injection and
 * {@code @Transactional} methods; they never import Spring MVC, Thymeleaf, or Jackson.
 */
package com.example.kanban.service;
