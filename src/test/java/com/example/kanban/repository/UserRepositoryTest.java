package com.example.kanban.repository;

import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.support.AccountFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class UserRepositoryTest {

    private static final UUID ALICE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ZOE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID LEGACY_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final Instant SEEDED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    UserRepositoryTest(UserRepository userRepository, JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedUsers() {
        AccountFixture.insert(jdbcTemplate);
        AccountFixture.insert(jdbcTemplate, ALICE_ID, "alice", "alice@example.test", "USER", true);
        AccountFixture.insert(jdbcTemplate, ZOE_ID, "Zoe", "zoe@example.test", "ADMIN", false);
        AccountFixture.insertLegacy(jdbcTemplate, LEGACY_ID, "legacy-user", "legacy@example.test");
    }

    @Test
    void listsEveryAccountOrderedByUsernameIgnoringCase() {
        assertThat(userRepository.findAllOrderedByUsername())
                .extracting(User::getUsername)
                .containsExactly("alice", "legacy-user", AccountFixture.DEFAULT_USERNAME, "Zoe");
    }

    @Test
    void mapsTheSeededAccountIncludingEmail() {
        User user = userRepository.findById(AccountFixture.DEFAULT_USER_ID).orElseThrow();

        assertThat(user.getId()).isEqualTo(AccountFixture.DEFAULT_USER_ID);
        assertThat(user.getUsername()).isEqualTo(AccountFixture.DEFAULT_USERNAME);
        assertThat(user.getEmail()).isEqualTo(AccountFixture.DEFAULT_EMAIL);
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.getCreatedAt()).isEqualTo(SEEDED_AT);
        assertThat(user.getUpdatedAt()).isEqualTo(SEEDED_AT);
    }

    @Test
    void mapsAccountRoleAndEnabledFlag() {
        User user = userRepository.findById(ZOE_ID).orElseThrow();

        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
        assertThat(user.isEnabled()).isFalse();
    }

    @Test
    void reportsWhetherAnAccountExists() {
        assertThat(userRepository.existsById(AccountFixture.DEFAULT_USER_ID)).isTrue();
        assertThat(userRepository.existsById(UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd")))
                .isFalse();
    }

    @Test
    void lookupsIgnoreCaseForUsernameAndEmail() {
        assertThat(userRepository.existsByUsernameIgnoreCase("ALICE")).isTrue();
        assertThat(userRepository.existsByUsernameIgnoreCase("nobody")).isFalse();
        assertThat(userRepository.existsByEmailIgnoreCase("ALICE@EXAMPLE.TEST")).isTrue();
        assertThat(userRepository.existsByEmailIgnoreCase("none@example.test")).isFalse();
    }

    @Test
    void findsCredentialsByUsernameOrEmailCaseInsensitively() {
        UserRepository.UserCredentials byUsername =
                userRepository.findCredentialsByLogin("ALICE").orElseThrow();
        UserRepository.UserCredentials byEmail =
                userRepository.findCredentialsByLogin("AlIcE@Example.Test").orElseThrow();

        assertThat(byUsername.getId()).isEqualTo(ALICE_ID);
        assertThat(byUsername.getEmail()).isEqualTo("alice@example.test");
        assertThat(byUsername.getPasswordHash()).startsWith("$2");
        assertThat(byEmail.getId()).isEqualTo(ALICE_ID);
        assertThat(userRepository.findCredentialsByLogin("missing")).isEmpty();
    }

    @Test
    void findsLegacyLocalAccountsWithTheirDisabledMarker() {
        UserRepository.UserCredentials credentials =
                userRepository.findCredentialsByLogin("legacy-user").orElseThrow();

        assertThat(credentials.getPasswordHash()).isEqualTo("!");
        assertThat(credentials.isEnabled()).isFalse();
        assertThat(userRepository.findLegacyLocalAccountIds()).containsExactly(LEGACY_ID);
    }

    @Test
    void reportsExistingRolesIncludingProjectManagers() {
        AccountFixture.insert(jdbcTemplate, UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                "pm", "pm@example.test", "PROJECT_MANAGER", true);

        assertThat(userRepository.existsByRole(UserRole.ADMIN)).isTrue();
        assertThat(userRepository.existsByRole(UserRole.USER)).isTrue();
        assertThat(userRepository.existsByRole(UserRole.PROJECT_MANAGER)).isTrue();
        assertThat(userRepository.findById(UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"))
                .orElseThrow().getRole()).isEqualTo(UserRole.PROJECT_MANAGER);
    }

    @Test
    void rejectsRolesOutsideTheV9CheckConstraint() {
        assertThatThrownBy(() -> AccountFixture.insert(jdbcTemplate, UUID.randomUUID(), "invalid-role",
                "invalid-role@example.test", "OWNER", true))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void usernamesAreUniqueCaseInsensitively() {
        assertThatThrownBy(() -> AccountFixture.insert(jdbcTemplate, UUID.randomUUID(), "ALICE",
                "unique@example.test", "USER", true))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void emailsAreUniqueCaseInsensitively() {
        assertThatThrownBy(() -> AccountFixture.insert(jdbcTemplate, UUID.randomUUID(), "unique-name",
                "ALICE@example.test", "USER", true))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dynamicUpdateOnlyWritesTheChangedColumn() {
        User user = userRepository.findById(ALICE_ID).orElseThrow();

        Map<String, Object> before = jdbcTemplate.queryForMap(
                "SELECT email, password_hash, role, enabled, username FROM users WHERE id = ?", ALICE_ID);

        user.changeEmail("changed@example.test");
        userRepository.save(user);
        userRepository.flush();

        Map<String, Object> after = jdbcTemplate.queryForMap(
                "SELECT email, password_hash, role, enabled, username FROM users WHERE id = ?", ALICE_ID);

        assertThat(after.get("email")).isEqualTo("changed@example.test");
        assertThat(after.get("password_hash")).isEqualTo(before.get("password_hash"));
        assertThat(after.get("role")).isEqualTo(before.get("role"));
        assertThat(after.get("enabled")).isEqualTo(before.get("enabled"));
        assertThat(after.get("username")).isEqualTo(before.get("username"));
    }
}
