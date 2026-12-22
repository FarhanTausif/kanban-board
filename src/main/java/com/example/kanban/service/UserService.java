package com.example.kanban.service;

import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read-only user directory for ticket pickers and JSON API clients (ADR-0021). It exposes only
 * {@code id}/{@code username} and never credentials; account creation, profile changes, and admin status/role
 * management belong to {@link AccountService}.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserSummaryResponse> listUsers() {
        return userRepository.findAllOrderedByUsername().stream()
                .map(user -> new UserSummaryResponse(user.getId(), user.getUsername()))
                .toList();
    }
}
