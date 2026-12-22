package com.example.kanban.controller;

import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only JSON directory under {@code /api/v1/users}. It exposes ids and usernames for ticket pickers and
 * API clients; it has no mutation routes (ADR-0021).
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserSummaryResponse> listUsers() {
        return userService.listUsers();
    }
}
