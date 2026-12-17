package com.example.kanban.service;

import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read-only user directory. There is no create, update, delete, or password operation while user management
 * is out of MVP scope; the directory exists so tickets can reference reporters, assignees, and testers
 * (ADR-0021).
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
