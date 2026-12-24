package com.example.kanban.service;

import com.example.kanban.dto.UserSummaryResponse;
import com.example.kanban.model.User;
import com.example.kanban.model.UserRole;
import com.example.kanban.repository.UserRepository;
import com.example.kanban.support.TestEntities;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final UUID ALICE_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID ZOE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
    }

    @Test
    void listUsersMapsIdAndUsernameInRepositoryOrder() {
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of(
                user(ALICE_ID, "alice"), user(ZOE_ID, "zoe")));

        assertThat(userService.listUsers()).containsExactly(
                new UserSummaryResponse(ALICE_ID, "alice"),
                new UserSummaryResponse(ZOE_ID, "zoe"));
        verify(userRepository).findAllOrderedByUsername();
    }

    @Test
    void listUsersReturnsAnEmptyListWhenTheDirectoryIsEmpty() {
        when(userRepository.findAllOrderedByUsername()).thenReturn(List.of());

        assertThat(userService.listUsers()).isEmpty();
    }

    private static User user(UUID id, String username) {
        return TestEntities.withId(new User(username, username + "@example.test", "encoded-hash",
                UserRole.USER, true), id);
    }
}
