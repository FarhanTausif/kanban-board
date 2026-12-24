package com.example.kanban.service;

import com.example.kanban.dto.InitialAdminRequest;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.UserRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final UUID ADMIN_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID LEGACY_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String PASSWORD = "correct-horse-battery-staple";

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(userRepository, projectRepository, passwordEncoder);
        lenient().when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) {
                TestEntities.withId(user, ADMIN_ID);
            }
            return user;
        });
    }

    @Test
    void provisionInitialAdminDoesNothingWhenAnAdminAlreadyExists() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(true);

        boolean created = accountService.provisionInitialAdmin(null);

        assertThat(created).isFalse();
        verify(userRepository, never()).save(any());
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminCreatesAnEnabledAdminAndAdoptsLegacyProjects() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("root")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("root@example.test")).thenReturn(false);
        when(userRepository.findLegacyLocalAccountIds()).thenReturn(List.of(LEGACY_ID));

        boolean created = accountService.provisionInitialAdmin(
                new InitialAdminRequest("  root ", "  ROOT@Example.Test ", PASSWORD));

        assertThat(created).isTrue();
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        User admin = saved.getValue();
        assertThat(admin.getUsername()).isEqualTo("root");
        assertThat(admin.getEmail()).isEqualTo("root@example.test");
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(admin.isEnabled()).isTrue();
        assertThat(passwordEncoder.matches(PASSWORD, passwordHashOf(admin))).isTrue();
        verify(projectRepository).reassignOwner(List.of(LEGACY_ID), ADMIN_ID);
    }

    @Test
    void provisionInitialAdminSkipsAdoptionWhenThereAreNoLegacyAccounts() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("root")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("root@example.test")).thenReturn(false);
        when(userRepository.findLegacyLocalAccountIds()).thenReturn(List.of());

        assertThat(accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", PASSWORD))).isTrue();

        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsMissingConfiguration() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(null))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("required");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsInvalidUsername() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("", "root@example.test", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("username");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsInvalidEmail() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "not-an-email", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("email");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsPasswordShorterThanFifteenCharacters() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", "short-password")))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("at least 15");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsCommonPasswordCaseInsensitively() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", "PasswordPassword")))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("common");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminAcceptsMinimumLengthNonCommonPassword() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("root")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("root@example.test")).thenReturn(false);
        when(userRepository.findLegacyLocalAccountIds()).thenReturn(List.of());

        assertThat(accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", "violet-lanterns"))).isTrue();

        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void provisionInitialAdminRejectsTakenUsername() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("root")).thenReturn(true);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", PASSWORD)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("username");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void provisionInitialAdminRejectsTakenEmail() {
        when(userRepository.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("root")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("root@example.test")).thenReturn(true);

        assertThatThrownBy(() -> accountService.provisionInitialAdmin(
                new InitialAdminRequest("root", "root@example.test", PASSWORD)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("email");
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectRepository);
    }

    private static String passwordHashOf(User user) {
        try {
            java.lang.reflect.Field field = User.class.getDeclaredField("passwordHash");
            field.setAccessible(true);
            return (String) field.get(user);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
