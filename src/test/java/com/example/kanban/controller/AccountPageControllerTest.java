package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.ChangePasswordRequest;
import com.example.kanban.dto.UpdateEmailRequest;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AccountPageController.class)
@AutoConfigureMockMvc(addFilters = false)
class AccountPageControllerTest {

    private static final UUID ACCOUNT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String PASSWORD = "correct-horse-battery-staple";
    private static final String NEW_PASSWORD = "another-strong-passphrase";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @Test
    void getAccountRendersTheProfileAndBothForms() throws Exception {
        when(accountService.currentAccount()).thenReturn(account("alice", "alice@example.test"));

        mockMvc.perform(get("/account").param("updated", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attribute("account", account("alice", "alice@example.test")))
                .andExpect(model().attributeExists("emailForm", "changePasswordForm"))
                .andExpect(content().string(containsString("Your email was updated.")))
                .andExpect(content().string(containsString("alice")))
                .andExpect(content().string(containsString("alice@example.test")))
                .andExpect(content().string(containsString("action=\"/account/email\"")))
                .andExpect(content().string(containsString("action=\"/account/password\"")))
                .andExpect(content().string(containsString("value=\"alice@example.test\"")))
                .andExpect(content().string(not(containsString("passwordHash"))));
    }

    @Test
    void updateEmailSavesTheNormalizedAddressAndRedirects() throws Exception {
        when(accountService.updateEmail(any(UpdateEmailRequest.class)))
                .thenReturn(account("alice", "new@example.test"));

        mockMvc.perform(post("/account/email").param("email", "new@example.test"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account?updated"));

        ArgumentCaptor<UpdateEmailRequest> request = ArgumentCaptor.forClass(UpdateEmailRequest.class);
        verify(accountService).updateEmail(request.capture());
        assertThat(request.getValue().email()).isEqualTo("new@example.test");
    }

    @Test
    void updateEmailRerendersWithFieldAndServiceErrors() throws Exception {
        when(accountService.currentAccount()).thenReturn(account("alice", "alice@example.test"));

        mockMvc.perform(post("/account/email").param("email", "not-an-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("emailForm", "email"))
                .andExpect(content().string(containsString("Enter a valid email address.")));

        when(accountService.updateEmail(any(UpdateEmailRequest.class)))
                .thenThrow(new DuplicateAccountException("email", "That email is already registered."));

        mockMvc.perform(post("/account/email").param("email", "taken@example.test"))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("emailForm", "email"))
                .andExpect(content().string(containsString("That email is already registered.")));

        when(accountService.updateEmail(any(UpdateEmailRequest.class)))
                .thenThrow(new IllegalArgumentException("email must be a valid email address"));

        mockMvc.perform(post("/account/email").param("email", "other@localhost"))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("emailForm", "email"))
                .andExpect(content().string(containsString("email must be a valid email address")));
    }

    @Test
    void changePasswordInvalidatesTheCurrentSessionAndRedirectsToLogin() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/account/password").session(session)
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?passwordChanged"));

        ArgumentCaptor<ChangePasswordRequest> request = ArgumentCaptor.forClass(ChangePasswordRequest.class);
        verify(accountService).changePassword(request.capture());
        assertThat(request.getValue().currentPassword()).isEqualTo(PASSWORD);
        assertThat(request.getValue().newPassword()).isEqualTo(NEW_PASSWORD);
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void changePasswordRerendersForValidationMismatchAndServiceErrors() throws Exception {
        when(accountService.currentAccount()).thenReturn(account("alice", "alice@example.test"));

        mockMvc.perform(post("/account/password")
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", "something-else-entirely"))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "confirmPassword"))
                .andExpect(content().string(containsString("Passwords do not match.")));

        doThrow(new InvalidRequestException("currentPassword", "Current password is incorrect."))
                .when(accountService).changePassword(any(ChangePasswordRequest.class));

        mockMvc.perform(post("/account/password")
                        .param("currentPassword", "wrong-password-here")
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "currentPassword"))
                .andExpect(content().string(containsString("Current password is incorrect.")));

        doThrow(new InvalidRequestException(
                "newPassword", "New password must be different from the current password."))
                .when(accountService).changePassword(any(ChangePasswordRequest.class));

        mockMvc.perform(post("/account/password")
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "newPassword"))
                .andExpect(content().string(containsString(
                        "New password must be different from the current password.")));
    }

    @Test
    void changePasswordDoesNotCallTheServiceWhenTheFormIsInvalid() throws Exception {
        when(accountService.currentAccount()).thenReturn(account("alice", "alice@example.test"));

        mockMvc.perform(post("/account/password")
                        .param("currentPassword", "")
                        .param("newPassword", "short")
                        .param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(view().name("account"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "currentPassword",
                        "newPassword", "confirmPassword"));

        verify(accountService, never()).changePassword(any());
    }

    private static AccountResponse account(String username, String email) {
        return new AccountResponse(ACCOUNT_ID, username, email, UserRole.USER, true,
                Instant.parse("2026-01-01T00:00:00Z"));
    }
}
