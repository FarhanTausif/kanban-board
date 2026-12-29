package com.example.kanban.repository;

import com.example.kanban.model.Project;
import com.example.kanban.model.ProjectMember;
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
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ProjectMemberRepositoryTest {

    private static final UUID FIRST_MEMBER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID SECOND_MEMBER_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID ABSENT_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final JdbcTemplate jdbcTemplate;

    ProjectMemberRepositoryTest(ProjectRepository projectRepository,
                                ProjectMemberRepository projectMemberRepository, JdbcTemplate jdbcTemplate) {
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void seedAccounts() {
        AccountFixture.insert(jdbcTemplate);
        AccountFixture.insert(jdbcTemplate, FIRST_MEMBER_ID, "alice", "alice@example.test", "USER", true);
        AccountFixture.insert(jdbcTemplate, SECOND_MEMBER_ID, "bob", "bob@example.test", "PROJECT_MANAGER",
                true);
    }

    @Test
    void roundTripsMembershipAndGeneratesIdAndTimestamp() {
        Project project = project("KAN", "Board");

        ProjectMember saved = projectMemberRepository.saveAndFlush(
                new ProjectMember(project.getId(), FIRST_MEMBER_ID));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getProjectId()).isEqualTo(project.getId());
        assertThat(saved.getUserId()).isEqualTo(FIRST_MEMBER_ID);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getCreatedAt()).isBeforeOrEqualTo(Instant.now());
        assertThat(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), FIRST_MEMBER_ID))
                .isTrue();
        assertThat(projectMemberRepository.findByProjectIdAndUserId(project.getId(), FIRST_MEMBER_ID))
                .get().extracting(ProjectMember::getId).isEqualTo(saved.getId());
    }

    @Test
    void listsMembersOfOnlyTheGivenProject() {
        Project project = project("KAN", "Board");
        Project other = project("OTH", "Other");
        projectMemberRepository.saveAndFlush(new ProjectMember(project.getId(), FIRST_MEMBER_ID));
        projectMemberRepository.saveAndFlush(new ProjectMember(project.getId(), SECOND_MEMBER_ID));
        projectMemberRepository.saveAndFlush(new ProjectMember(other.getId(), FIRST_MEMBER_ID));

        List<ProjectMember> members =
                projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(project.getId());

        assertThat(members).extracting(ProjectMember::getUserId)
                .containsExactlyInAnyOrder(FIRST_MEMBER_ID, SECOND_MEMBER_ID);
        assertThat(projectMemberRepository.existsByProjectIdAndUserId(other.getId(), SECOND_MEMBER_ID))
                .isFalse();
        assertThat(projectMemberRepository.findByProjectIdAndUserId(other.getId(), SECOND_MEMBER_ID))
                .isEmpty();
    }

    @Test
    void rejectsDuplicateMembershipForTheSameProjectAndUser() {
        Project project = project("KAN", "Board");
        projectMemberRepository.saveAndFlush(new ProjectMember(project.getId(), FIRST_MEMBER_ID));

        assertThatThrownBy(() -> projectMemberRepository.saveAndFlush(
                new ProjectMember(project.getId(), FIRST_MEMBER_ID)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsAnUnknownProjectReference() {
        assertThatThrownBy(() -> projectMemberRepository.saveAndFlush(
                new ProjectMember(UUID.randomUUID(), FIRST_MEMBER_ID)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void rejectsAnUnknownUserReference() {
        Project project = project("KAN", "Board");

        assertThatThrownBy(() -> projectMemberRepository.saveAndFlush(
                new ProjectMember(project.getId(), ABSENT_ID)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deleteByProjectIdRemovesOnlyThatProjectsMemberships() {
        Project project = project("KAN", "Board");
        Project other = project("OTH", "Other");
        projectMemberRepository.saveAndFlush(new ProjectMember(project.getId(), FIRST_MEMBER_ID));
        projectMemberRepository.saveAndFlush(new ProjectMember(other.getId(), FIRST_MEMBER_ID));

        projectMemberRepository.deleteByProjectId(project.getId());

        assertThat(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(project.getId()))
                .isEmpty();
        assertThat(projectMemberRepository.findByProjectIdOrderByCreatedAtAscIdAsc(other.getId()))
                .hasSize(1);
    }

    private Project project(String prefix, String name) {
        return projectRepository.saveAndFlush(
                new Project(AccountFixture.DEFAULT_USER_ID, prefix, name, null));
    }
}
