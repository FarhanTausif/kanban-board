package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.exception.AccountNotFoundException;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AdminPageController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminPageControllerTest {

    private static final UUID ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TARGET_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    private final Principal principal = () -> "root";

    @BeforeEach
    void stubCurrentAdmin() {
        when(accountService.currentAccount()).thenReturn(account(ADMIN_ID, "root", "root@example.test",
                UserRole.ADMIN, true));
    }

    @Test
    void getUsersRendersAccountsRolesAndStatusControls() throws Exception {
        when(accountService.listAccounts()).thenReturn(List.of(
                account(ADMIN_ID, "root", "root@example.test", UserRole.ADMIN, true),
                account(TARGET_ID, "alice", "alice@example.test", UserRole.USER, false)));

        mockMvc.perform(get("/admin/users").principal(principal)
                        .flashAttr("adminError", "You cannot disable your own account."))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-users"))
                .andExpect(model().attribute("roles", UserRole.values()))
                .andExpect(content().string(containsString("You cannot disable your own account.")))
                .andExpect(content().string(containsString("root@example.test")))
                .andExpect(content().string(containsString("alice@example.test")))
                .andExpect(content().string(containsString("You")))
                .andExpect(content().string(containsString("/admin/users/" + TARGET_ID + "/status")))
                .andExpect(content().string(containsString("/admin/users/" + TARGET_ID + "/role")))
                .andExpect(content().string(containsString("Disabled")));
    }

    @Test
    void changeStatusCallsTheServiceAndRedirects() throws Exception {
        mockMvc.perform(post("/admin/users/{accountId}/status", TARGET_ID)
                        .principal(principal)
                        .param("enabled", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        verify(accountService).changeEnabled(TARGET_ID, false);
    }

    @Test
    void changeStatusSurfacesForbiddenOperationsAsAFlashError() throws Exception {
        when(accountService.changeEnabled(TARGET_ID, false))
                .thenThrow(new ForbiddenOperationException("The last active administrator cannot be disabled."));

        mockMvc.perform(post("/admin/users/{accountId}/status", TARGET_ID)
                        .principal(principal)
                        .param("enabled", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError",
                        "The last active administrator cannot be disabled."));
    }

    @Test
    void changeStatusRejectsAMissingOrMalformedFlagWithoutCallingTheService() throws Exception {
        mockMvc.perform(post("/admin/users/{accountId}/status", TARGET_ID).principal(principal))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError", "Choose whether the account should be enabled."));
        mockMvc.perform(post("/admin/users/{accountId}/status", TARGET_ID).principal(principal)
                        .param("enabled", "maybe"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError", "Choose whether the account should be enabled."));

        verify(accountService, never()).changeEnabled(TARGET_ID, false);
    }

    @Test
    void changeRoleCallsTheServiceAndRedirects() throws Exception {
        mockMvc.perform(post("/admin/users/{accountId}/role", TARGET_ID)
                        .principal(principal)
                        .param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        verify(accountService).changeRole(TARGET_ID, UserRole.ADMIN);
    }

    @Test
    void changeRoleSurfacesForbiddenOperationsAndRejectsMalformedRoles() throws Exception {
        when(accountService.changeRole(TARGET_ID, UserRole.USER))
                .thenThrow(new ForbiddenOperationException("The last active administrator cannot be demoted."));

        mockMvc.perform(post("/admin/users/{accountId}/role", TARGET_ID)
                        .principal(principal)
                        .param("role", "USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError",
                        "The last active administrator cannot be demoted."));

        mockMvc.perform(post("/admin/users/{accountId}/role", TARGET_ID)
                        .principal(principal)
                        .param("role", "SUPERUSER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError", "Choose a valid role."));
        mockMvc.perform(post("/admin/users/{accountId}/role", TARGET_ID).principal(principal))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError", "Choose a valid role."));

        verify(accountService, never()).changeRole(TARGET_ID, null);
    }

    @Test
    void missingAccountRendersTheNotFoundPage() throws Exception {
        when(accountService.changeEnabled(TARGET_ID, false))
                .thenThrow(new AccountNotFoundException(TARGET_ID));

        mockMvc.perform(post("/admin/users/{accountId}/status", TARGET_ID)
                        .principal(principal)
                        .param("enabled", "false"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void malformedAccountIdRendersBadRequest() throws Exception {
        mockMvc.perform(post("/admin/users/{accountId}/status", "not-a-uuid")
                        .principal(principal)
                        .param("enabled", "false"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"));
    }

    @Test
    void forbiddenAdminAccessRendersTheForbiddenPage() throws Exception {
        when(accountService.listAccounts())
                .thenThrow(new ForbiddenOperationException("Administrator access is required."));

        mockMvc.perform(get("/admin/users").principal(principal))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"))
                .andExpect(content().string(containsString("Access denied")));
    }

    @Test
    void duplicateAccountConflictsRenderTheConflictPage() throws Exception {
        when(accountService.changeRole(TARGET_ID, UserRole.ADMIN))
                .thenThrow(new DuplicateAccountException("email", "That email is already registered."));

        mockMvc.perform(post("/admin/users/{accountId}/role", TARGET_ID)
                        .principal(principal)
                        .param("role", "ADMIN"))
                .andExpect(status().isConflict())
                .andExpect(view().name("error/409"))
                .andExpect(content().string(containsString("Conflict")));
    }

    private static AccountResponse account(UUID id, String username, String email, UserRole role,
                                           boolean enabled) {
        return new AccountResponse(id, username, email, role, enabled,
                Instant.parse("2026-01-01T00:00:00Z"));
    }
}
