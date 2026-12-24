package com.example.kanban.config;

import com.example.kanban.dto.InitialAdminRequest;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.service.AccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class InitialAdminBootstrapTest {

    @Mock
    private AccountService accountService;

    @Test
    void doesNothingWhenBootstrapIsDisabled() {
        InitialAdminBootstrap bootstrap = new InitialAdminBootstrap(accountService,
                new AdminBootstrapProperties(false, "", "", ""));

        bootstrap.run(null);

        verifyNoInteractions(accountService);
    }

    @Test
    void provisionsTheAdminFromConfigurationWhenEnabled() {
        InitialAdminBootstrap bootstrap = new InitialAdminBootstrap(accountService,
                new AdminBootstrapProperties(true, "root", "root@example.test", "correct-horse-battery"));

        bootstrap.run(null);

        ArgumentCaptor<InitialAdminRequest> request = ArgumentCaptor.forClass(InitialAdminRequest.class);
        verify(accountService).provisionInitialAdmin(request.capture());
        assertThat(request.getValue().username()).isEqualTo("root");
        assertThat(request.getValue().email()).isEqualTo("root@example.test");
        assertThat(request.getValue().password()).isEqualTo("correct-horse-battery");
    }

    @Test
    void failsStartupWhenConfigurationIsMissingOrInvalidAndNoAdminExists() {
        InitialAdminBootstrap bootstrap = new InitialAdminBootstrap(accountService,
                new AdminBootstrapProperties(true, "", "", ""));
        doThrow(new InvalidRequestException("username", "username must not be blank"))
                .when(accountService).provisionInitialAdmin(any());

        assertThatThrownBy(() -> bootstrap.run(null))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("username");
    }
}
