package com.example.kanban.config;

import com.example.kanban.dto.InitialAdminRequest;
import com.example.kanban.service.AccountService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first ADMIN account from configuration when none exists yet. An existing admin makes this
 * runner a no-op without validating the environment variables. Missing or invalid configuration when no
 * admin exists fails startup on purpose (ADR-0025).
 */
@Component
class InitialAdminBootstrap implements ApplicationRunner {

    private final AccountService accountService;
    private final AdminBootstrapProperties properties;

    InitialAdminBootstrap(AccountService accountService, AdminBootstrapProperties properties) {
        this.accountService = accountService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        accountService.provisionInitialAdmin(new InitialAdminRequest(
                properties.username(), properties.email(), properties.password()));
    }
}
