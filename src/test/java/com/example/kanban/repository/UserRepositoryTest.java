package com.example.kanban.repository;

import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.support.LocalUserFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class UserRepositoryTest {

    private static final UUID ALICE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ZOE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final Instant SEEDED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    UserRepositoryTest(UserRepository userRepository, JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedUsers() {
        LocalUserFixture.insert(jdbcTemplate);
        LocalUserFixture.insert(jdbcTemplate, ALICE_ID, "alice", "USER", true);
        LocalUserFixture.insert(jdbcTemplate, ZOE_ID, "Zoe", "ADMIN", false);
    }

    @Test
    void listsEveryAccountOrderedByUsernameIgnoringCase() {
        assertThat(userRepository.findAllOrderedByUsername())
                .extracting(User::getUsername)
                .containsExactly("alice", LocalUserFixture.LOCAL_USERNAME, "Zoe");
    }

    @Test
    void mapsTheSeededLocalAccount() {
        User user = userRepository.findById(LocalUserFixture.LOCAL_USER_ID).orElseThrow();

        assertThat(user.getId()).isEqualTo(LocalUserFixture.LOCAL_USER_ID);
        assertThat(user.getUsername()).isEqualTo(LocalUserFixture.LOCAL_USERNAME);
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
        assertThat(userRepository.existsById(LocalUserFixture.LOCAL_USER_ID)).isTrue();
        assertThat(userRepository.existsById(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")))
                .isFalse();
    }
}
