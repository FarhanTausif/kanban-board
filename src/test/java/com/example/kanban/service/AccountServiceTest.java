package com.example.kanban.service;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.ChangePasswordRequest;
import com.example.kanban.dto.InitialAdminRequest;
import com.example.kanban.dto.RegisterRequest;
import com.example.kanban.dto.UpdateEmailRequest;
import com.example.kanban.exception.AccountNotFoundException;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.ForbiddenOperationException;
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
import java.util.Optional;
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

    private static final UUID ACTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TARGET_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ADMIN_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID LEGACY_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String PASSWORD = "correct-horse-battery-staple";
    private static final String NEW_PASSWORD = "another-strong-passphrase";

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private SessionRevocation sessionRevocation;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(userRepository, projectRepository, passwordEncoder,
                currentUserProvider, sessionRevocation);
        lenient().when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) {
                TestEntities.withId(user, ADMIN_ID);
            }
            return user;
        });
        lenient().when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) {
                TestEntities.withId(user, ADMIN_ID);
            }
            return user;
        });
        lenient().when(currentUserProvider.currentUserId()).thenReturn(ACTOR_ID);
    }

    @Test
    void registerNormalizesInputHashesThePasswordAndReturnsAProfile() {
        when(userRepository.existsByUsernameIgnoreCase("NewUser")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("new.user@example.test")).thenReturn(false);

        AccountResponse response = accountService.register(
                new RegisterRequest("  NewUser  ", "  New.User@Example.TEST ", PASSWORD));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        User user = saved.getValue();
        assertThat(user.getUsername()).isEqualTo("NewUser");
        assertThat(user.getEmail()).isEqualTo("new.user@example.test");
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.isEnabled()).isTrue();
        assertThat(passwordHashOf(user)).isNotEqualTo(PASSWORD).startsWith("$2");
        assertThat(passwordEncoder.matches(PASSWORD, passwordHashOf(user))).isTrue();
        assertThat(response.id()).isEqualTo(ADMIN_ID);
        assertThat(response.username()).isEqualTo("NewUser");
        assertThat(response.email()).isEqualTo("new.user@example.test");
        assertThat(response.role()).isEqualTo(UserRole.USER);
        assertThat(response.enabled()).isTrue();
        assertThat(response.createdAt()).isNotNull();
    }

    @Test
    void registerRejectsDuplicateUsernameWithFieldDetails() {
        when(userRepository.existsByUsernameIgnoreCase("taken")).thenReturn(true);

        assertThatThrownBy(() -> accountService.register(
                new RegisterRequest("taken", "taken@example.test", PASSWORD)))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("username"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerRejectsDuplicateEmailWithFieldDetails() {
        when(userRepository.existsByUsernameIgnoreCase("new-user")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("taken@example.test")).thenReturn(true);

        assertThatThrownBy(() -> accountService.register(
                new RegisterRequest("new-user", "TAKEN@example.test", PASSWORD)))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("email"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerValidatesUsernameEmailAndPasswordRules() {
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("ab", "a@example.test", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("username");
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("a".repeat(31),
                "a@example.test", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("username");
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("bad@name",
                "a@example.test", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("username");
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("valid", "not-an-email", PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("email");
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("valid",
                "a@example.test", "too-short")))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("password");
        assertThatThrownBy(() -> accountService.register(new RegisterRequest("valid",
                "a@example.test", "é".repeat(37))))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("bytes");
        verifyNoInteractions(userRepository, projectRepository, sessionRevocation);
    }

    @Test
    void currentAccountResolvesTheAuthenticatedAccount() {
        User user = TestEntities.withId(
                new User("alice", "alice@example.test", passwordEncoder.encode(PASSWORD), UserRole.USER, true),
                ACTOR_ID);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(user));

        AccountResponse response = accountService.currentAccount();

        assertThat(response.id()).isEqualTo(ACTOR_ID);
        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.email()).isEqualTo("alice@example.test");
        assertThat(response.role()).isEqualTo(UserRole.USER);
        assertThat(response.enabled()).isTrue();
    }

    @Test
    void currentAccountThrowsWhenTheAccountNoLongerExists() {
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.currentAccount())
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void updateEmailNormalizesAndSavesTheAccount() {
        User user = user(ACTOR_ID, "alice", "old@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailIgnoreCase("new@example.test")).thenReturn(false);

        AccountResponse response = accountService.updateEmail(
                new UpdateEmailRequest("  NEW@Example.Test "));

        assertThat(user.getEmail()).isEqualTo("new@example.test");
        assertThat(response.email()).isEqualTo("new@example.test");
        verify(userRepository).saveAndFlush(user);
    }

    @Test
    void updateEmailAllowsKeepingTheSameAddressAndRejectsAnotherAccountsAddress() {
        User user = user(ACTOR_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(user));

        accountService.updateEmail(new UpdateEmailRequest("ALICE@example.test"));
        assertThat(user.getEmail()).isEqualTo("alice@example.test");
        verify(userRepository, never()).existsByEmailIgnoreCase(any());

        user.changeEmail("alice@example.test");
        when(userRepository.existsByEmailIgnoreCase("taken@example.test")).thenReturn(true);

        assertThatThrownBy(() -> accountService.updateEmail(new UpdateEmailRequest("taken@example.test")))
                .isInstanceOfSatisfying(DuplicateAccountException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("email"));
    }

    @Test
    void changePasswordVerifiesTheCurrentPasswordThenHashesAndRevokesSessions() {
        String oldHash = passwordEncoder.encode(PASSWORD);
        User user = user(ACTOR_ID, "alice", "alice@example.test", oldHash, UserRole.USER, true);
        UserRepository.UserCredentials credentials = credentials(ACTOR_ID, oldHash, UserRole.USER, true);
        when(userRepository.findCredentialsById(ACTOR_ID)).thenReturn(Optional.of(credentials));
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(user));

        accountService.changePassword(new ChangePasswordRequest(PASSWORD, NEW_PASSWORD));

        assertThat(passwordHashOf(user)).isNotEqualTo(oldHash).startsWith("$2");
        assertThat(passwordEncoder.matches(NEW_PASSWORD, passwordHashOf(user))).isTrue();
        verify(userRepository).save(user);
        verify(sessionRevocation).revokeAll(ACTOR_ID);
    }

    @Test
    void changePasswordRejectsWrongCurrentSameOrInvalidNewPassword() {
        String oldHash = passwordEncoder.encode(PASSWORD);
        UserRepository.UserCredentials credentials = credentials(ACTOR_ID, oldHash, UserRole.USER, true);
        when(userRepository.findCredentialsById(ACTOR_ID)).thenReturn(Optional.of(credentials));

        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordRequest("wrong-password-here", NEW_PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("Current password");
        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordRequest(null, NEW_PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("Current password");
        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordRequest(PASSWORD, PASSWORD)))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("different");
        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordRequest(PASSWORD, "short")))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("password");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void changePasswordThrowsWhenCredentialsAreMissing() {
        when(userRepository.findCredentialsById(ACTOR_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.changePassword(
                new ChangePasswordRequest(PASSWORD, NEW_PASSWORD)))
                .isInstanceOf(AccountNotFoundException.class);
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void listAccountsReturnsProfilesOnlyForAnEnabledAdmin() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User alice = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of(alice, admin));

        List<AccountResponse> accounts = accountService.listAccounts();

        assertThat(accounts).extracting(AccountResponse::username).containsExactly("alice", "root");
        assertThat(accounts).allSatisfy(response -> {
            assertThat(response.email()).isNotBlank();
            assertThat(response.createdAt()).isNotNull();
        });
    }

    @Test
    void listAccountsRejectsNonAdminsDisabledAdminsAndMissingActors() {
        User regular = user(ACTOR_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(regular));
        assertThatThrownBy(() -> accountService.listAccounts())
                .isInstanceOf(ForbiddenOperationException.class);

        User disabledAdmin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, false);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(disabledAdmin));
        assertThatThrownBy(() -> accountService.listAccounts())
                .isInstanceOf(ForbiddenOperationException.class);

        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> accountService.listAccounts())
                .isInstanceOf(ForbiddenOperationException.class);
        verify(userRepository, never()).findAllOrderedByUsername();
    }

    @Test
    void changeEnabledRejectsSelfDisableAndDisablingTheLastActiveAdmin() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> accountService.changeEnabled(ACTOR_ID, false))
                .isInstanceOf(ForbiddenOperationException.class).hasMessageContaining("your own account");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);

        User otherAdmin = user(TARGET_ID, "other-admin", "other@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.findActiveByRoleForUpdate(UserRole.ADMIN))
                .thenReturn(List.of(otherAdmin));

        assertThatThrownBy(() -> accountService.changeEnabled(TARGET_ID, false))
                .isInstanceOf(ForbiddenOperationException.class).hasMessageContaining("last active");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void changeEnabledDisablesAnAccountAndRevokesItsSessions() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        AccountResponse response = accountService.changeEnabled(TARGET_ID, false);

        assertThat(target.isEnabled()).isFalse();
        assertThat(response.enabled()).isFalse();
        verify(userRepository).save(target);
        verify(sessionRevocation).revokeAll(TARGET_ID);
    }

    @Test
    void changeEnabledEnablesAnAccountWithoutRevokingSessions() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, false);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        AccountResponse response = accountService.changeEnabled(TARGET_ID, true);

        assertThat(target.isEnabled()).isTrue();
        assertThat(response.enabled()).isTrue();
        verify(userRepository).save(target);
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void changeEnabledTreatsAnAlreadyMatchingStatusAsANoOpButStillRevokesDisabledSessions() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        accountService.changeEnabled(TARGET_ID, true);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void changeRoleRejectsSelfChangesAndDemotingTheLastActiveAdmin() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> accountService.changeRole(ACTOR_ID, UserRole.USER))
                .isInstanceOf(ForbiddenOperationException.class).hasMessageContaining("own role");

        User otherAdmin = user(TARGET_ID, "other-admin", "other@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.findActiveByRoleForUpdate(UserRole.ADMIN))
                .thenReturn(List.of(otherAdmin));

        assertThatThrownBy(() -> accountService.changeRole(TARGET_ID, UserRole.USER))
                .isInstanceOf(ForbiddenOperationException.class).hasMessageContaining("last active");
        assertThatThrownBy(() -> accountService.changeRole(TARGET_ID, UserRole.PROJECT_MANAGER))
                .isInstanceOf(ForbiddenOperationException.class).hasMessageContaining("last active");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);
    }

    @Test
    void changeEnabledAllowsDisablingAnAdminWhenAnotherActiveAdminExists() {
        User actor = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(actor));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));
        when(userRepository.findActiveByRoleForUpdate(UserRole.ADMIN))
                .thenReturn(List.of(actor, target));

        AccountResponse response = accountService.changeEnabled(TARGET_ID, false);

        assertThat(response.enabled()).isFalse();
        verify(userRepository).save(target);
        verify(sessionRevocation).revokeAll(TARGET_ID);
    }

    @Test
    void changeRoleAllowsDemotingAnAdminWhenAnotherActiveAdminExists() {
        User actor = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.ADMIN, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(actor));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));
        when(userRepository.findActiveByRoleForUpdate(UserRole.ADMIN))
                .thenReturn(List.of(actor, target));

        AccountResponse response = accountService.changeRole(TARGET_ID, UserRole.USER);

        assertThat(response.role()).isEqualTo(UserRole.USER);
        verify(userRepository).save(target);
        verify(sessionRevocation).revokeAll(TARGET_ID);
    }

    @Test
    void changeRoleUpdatesTheRoleAndRevokesTheTargetSessions() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        AccountResponse response = accountService.changeRole(TARGET_ID, UserRole.ADMIN);

        assertThat(target.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(response.role()).isEqualTo(UserRole.ADMIN);
        verify(userRepository).save(target);
        verify(sessionRevocation).revokeAll(TARGET_ID);
    }

    @Test
    void changeRoleCanAssignTheProjectManagerRole() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        AccountResponse response = accountService.changeRole(TARGET_ID, UserRole.PROJECT_MANAGER);

        assertThat(target.getRole()).isEqualTo(UserRole.PROJECT_MANAGER);
        assertThat(response.role()).isEqualTo(UserRole.PROJECT_MANAGER);
        verify(userRepository).save(target);
        verify(sessionRevocation).revokeAll(TARGET_ID);
    }

    @Test
    void changeRoleValidatesTheRoleAndIgnoresANoOp() {
        User admin = user(ACTOR_ID, "root", "root@example.test", PASSWORD, UserRole.ADMIN, true);
        User target = user(TARGET_ID, "alice", "alice@example.test", PASSWORD, UserRole.USER, true);
        when(userRepository.findById(ACTOR_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(TARGET_ID)).thenReturn(Optional.of(target));

        assertThatThrownBy(() -> accountService.changeRole(TARGET_ID, null))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining("role");

        accountService.changeRole(TARGET_ID, UserRole.USER);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(sessionRevocation);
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

    private static User user(UUID id, String username, String email, String rawPasswordOrHash, UserRole role,
                             boolean enabled) {
        return TestEntities.withId(new User(username, email, rawPasswordOrHash, role, enabled), id);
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

    private static UserRepository.UserCredentials credentials(UUID id, String hash, UserRole role,
                                                               boolean enabled) {
        UserRepository.UserCredentials credentials = org.mockito.Mockito.mock(
                UserRepository.UserCredentials.class);
        lenient().when(credentials.getId()).thenReturn(id);
        lenient().when(credentials.getUsername()).thenReturn("alice");
        lenient().when(credentials.getEmail()).thenReturn("alice@example.test");
        lenient().when(credentials.getPasswordHash()).thenReturn(hash);
        lenient().when(credentials.getRole()).thenReturn(role);
        lenient().when(credentials.isEnabled()).thenReturn(enabled);
        return credentials;
    }
}
