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
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Registration, self-service profile changes, admin account management, and initial-admin provisioning.
 *
 * <p>Passwords enter this service only through request records, are immediately encoded with BCrypt before
 * persistence, and are never returned or logged (ADR-0024, ADR-0025).
 */
@Service
public class AccountService {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Set<String> COMMON_PASSWORDS = loadCommonPasswords();

    private static Set<String> loadCommonPasswords() {
        try (InputStream in = new ClassPathResource("common-passwords.txt").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8)
                    .lines()
                    .map(String::strip)
                    .filter(line -> !line.isEmpty())
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final SessionRevocation sessionRevocation;

    public AccountService(UserRepository userRepository, ProjectRepository projectRepository,
                          PasswordEncoder passwordEncoder, CurrentUserProvider currentUserProvider,
                          SessionRevocation sessionRevocation) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserProvider = currentUserProvider;
        this.sessionRevocation = sessionRevocation;
    }

    @Transactional
    public AccountResponse register(RegisterRequest request) {
        String username = normalizeUsername(request.username());
        String email = normalizeEmail(request.email());
        String password = validatePassword(request.password());
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateAccountException("username", "That username is already taken.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateAccountException("email", "That email is already registered.");
        }
        User saved;
        try {
            saved = userRepository.saveAndFlush(new User(username, email, passwordEncoder.encode(password),
                    UserRole.USER, true));
        } catch (DataIntegrityViolationException exception) {
            if (isUsernameConstraintViolation(exception)) {
                throw new DuplicateAccountException("username", "That username is already taken.");
            }
            if (isEmailConstraintViolation(exception)) {
                throw new DuplicateAccountException("email", "That email is already registered.");
            }
            throw exception;
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public AccountResponse currentAccount() {
        return toResponse(findUser(currentUserProvider.currentUserId()));
    }

    @Transactional
    public AccountResponse updateEmail(UpdateEmailRequest request) {
        User user = findUser(currentUserProvider.currentUserId());
        String email = normalizeEmail(request.email());
        if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateAccountException("email", "That email is already registered.");
        }
        user.changeEmail(email);
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (isEmailConstraintViolation(exception)) {
                throw new DuplicateAccountException("email", "That email is already registered.");
            }
            throw exception;
        }
        return toResponse(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        UUID userId = currentUserProvider.currentUserId();
        UserRepository.UserCredentials credentials = userRepository.findCredentialsById(userId)
                .orElseThrow(() -> new AccountNotFoundException(userId));
        String currentPassword = request.currentPassword() == null ? "" : request.currentPassword();
        if (!passwordEncoder.matches(currentPassword, credentials.getPasswordHash())) {
            throw new InvalidRequestException("currentPassword", "Current password is incorrect.");
        }
        String newPassword = validatePassword(request.newPassword());
        if (passwordEncoder.matches(newPassword, credentials.getPasswordHash())) {
            throw new InvalidRequestException(
                    "newPassword", "New password must be different from the current password.");
        }
        User user = findUser(userId);
        user.changePasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        sessionRevocation.revokeAll(userId);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listAccounts() {
        requireCurrentAdmin();
        return userRepository.findAllOrderedByUsername().stream()
                .map(AccountService::toResponse)
                .toList();
    }

    @Transactional
    public AccountResponse changeEnabled(UUID accountId, boolean enabled) {
        User actor = requireCurrentAdmin();
        User target = findUser(accountId);
        if (!enabled && target.getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("You cannot disable your own account.");
        }
        List<User> activeAdmins = userRepository.findActiveByRoleForUpdate(UserRole.ADMIN);
        if (!enabled && target.getRole() == UserRole.ADMIN && target.isEnabled()
                && activeAdmins.size() <= 1) {
            throw new ForbiddenOperationException("The last active administrator cannot be disabled.");
        }
        if (target.isEnabled() != enabled) {
            target.changeEnabled(enabled);
            userRepository.save(target);
        }
        if (!enabled) {
            sessionRevocation.revokeAll(accountId);
        }
        return AccountService.toResponse(target);
    }

    @Transactional
    public AccountResponse changeRole(UUID accountId, UserRole role) {
        User actor = requireCurrentAdmin();
        User target = findUser(accountId);
        if (target.getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("You cannot change your own role.");
        }
        if (role == null) {
            throw new InvalidRequestException("role", "role is required");
        }
        List<User> activeAdmins = userRepository.findActiveByRoleForUpdate(UserRole.ADMIN);
        if (target.getRole() == UserRole.ADMIN && target.isEnabled() && role != UserRole.ADMIN
                && activeAdmins.size() <= 1) {
            throw new ForbiddenOperationException("The last active administrator cannot be demoted.");
        }
        if (target.getRole() != role) {
            target.changeRole(role);
            userRepository.save(target);
            sessionRevocation.revokeAll(accountId);
        }
        return AccountService.toResponse(target);
    }

    /**
     * Creates the first ADMIN from startup configuration when no ADMIN account exists yet. Existing admins
     * are never modified, and an existing non-admin account is never promoted. Legacy local-user projects are
     * transferred to the first admin so development boards survive strict owner isolation.
     */
    @Transactional
    public boolean provisionInitialAdmin(InitialAdminRequest request) {
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            return false;
        }
        if (request == null) {
            throw new InvalidRequestException(
                    "Initial admin configuration is required when no ADMIN account exists");
        }
        String username = normalizeUsername(request.username());
        String email = normalizeEmail(request.email());
        String password = validatePassword(request.password());
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalStateException(
                    "Cannot create the initial admin: username " + username + " is already in use");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException(
                    "Cannot create the initial admin: email " + email + " is already in use");
        }
        User admin = userRepository.saveAndFlush(new User(username, email, passwordEncoder.encode(password),
                UserRole.ADMIN, true));
        List<UUID> legacyIds = userRepository.findLegacyLocalAccountIds();
        if (!legacyIds.isEmpty()) {
            projectRepository.reassignOwner(legacyIds, admin.getId());
        }
        return true;
    }

    private User requireCurrentAdmin() {
        User actor = userRepository.findById(currentUserProvider.currentUserId())
                .orElseThrow(() -> new ForbiddenOperationException("Administrator access is required."));
        if (actor.getRole() != UserRole.ADMIN || !actor.isEnabled()) {
            throw new ForbiddenOperationException("Administrator access is required.");
        }
        return actor;
    }

    private User findUser(UUID accountId) {
        return userRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }

    static String normalizeUsername(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("username", "username must not be blank");
        }
        String username = value.trim();
        if (username.length() < User.MIN_USERNAME_LENGTH || username.length() > User.MAX_USERNAME_LENGTH
                || !USERNAME.matcher(username).matches()) {
            throw new InvalidRequestException("username",
                    "username must be " + User.MIN_USERNAME_LENGTH + "-" + User.MAX_USERNAME_LENGTH
                            + " letters, digits, '.', '_' or '-'");
        }
        return username;
    }

    static String normalizeEmail(String value) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("email", "email must not be blank");
        }
        String email = value.trim().toLowerCase(Locale.ROOT);
        if (email.length() > User.MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches()) {
            throw new InvalidRequestException("email", "email must be a valid email address");
        }
        return email;
    }

    static String validatePassword(String value) {
        if (value == null || value.length() < User.MIN_PASSWORD_LENGTH) {
            throw new InvalidRequestException("password",
                    "password must be at least " + User.MIN_PASSWORD_LENGTH + " characters");
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > User.MAX_PASSWORD_BYTES) {
            throw new InvalidRequestException("password",
                    "password must be at most " + User.MAX_PASSWORD_BYTES + " UTF-8 bytes");
        }
        if (COMMON_PASSWORDS.contains(value.toLowerCase(Locale.ROOT))) {
            throw new InvalidRequestException("password",
                    "password is too common; choose a less predictable password");
        }
        return value;
    }

    /**
     * Constraint names for the case-insensitive unique columns on {@code users}. A concurrent registration or
     * email change can pass the pre-check and still hit one of these indexes; the violation is translated
     * back into a duplicate-account conflict so the controller can re-render the form instead of surfacing a
     * 500 error.
     */
    private static final String USERNAME_CONSTRAINT = "uq_users_username";
    private static final String USERNAME_LOWER_CONSTRAINT = "uq_users_username_lower";
    private static final String EMAIL_CONSTRAINT = "uq_users_email_lower";

    private static boolean isUsernameConstraintViolation(DataIntegrityViolationException exception) {
        return constraintMessageContains(exception, USERNAME_CONSTRAINT, USERNAME_LOWER_CONSTRAINT);
    }

    private static boolean isEmailConstraintViolation(DataIntegrityViolationException exception) {
        return constraintMessageContains(exception, EMAIL_CONSTRAINT);
    }

    private static boolean constraintMessageContains(DataIntegrityViolationException exception,
                                                     String... constraintNames) {
        Throwable cause = exception;
        while (cause != null) {
            String message = cause.getMessage();
            if (message != null) {
                for (String name : constraintNames) {
                    if (message.contains(name)) {
                        return true;
                    }
                }
            }
            Throwable next = cause.getCause();
            if (next == cause) {
                return false;
            }
            cause = next;
        }
        return false;
    }

    private static AccountResponse toResponse(User user) {
        return new AccountResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                user.isEnabled(), user.getCreatedAt());
    }
}
