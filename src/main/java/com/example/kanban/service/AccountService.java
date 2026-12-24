package com.example.kanban.service;

import com.example.kanban.dto.InitialAdminRequest;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.ProjectRepository;
import com.example.kanban.repository.UserRepository;
import org.springframework.core.io.ClassPathResource;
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
 * Initial-admin provisioning for the security foundation.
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

    public AccountService(UserRepository userRepository, ProjectRepository projectRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.passwordEncoder = passwordEncoder;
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
}
