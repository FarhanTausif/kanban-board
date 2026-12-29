package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.RegisterRequest;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.security.Principal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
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

@WebMvcTest(AuthPageController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthPageControllerTest {

    private static final UUID ACCOUNT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String PASSWORD = "correct-horse-battery-staple";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @Test
    void getLoginRendersTheSignInFormAndStatusMessages() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Sign in")))
                .andExpect(content().string(containsString("action=\"/login\"")))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("Create an account")));

        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(content().string(containsString("Invalid username/email or password")));
        mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(content().string(containsString("You have been signed out")));
        mockMvc.perform(get("/login").param("registered", ""))
                .andExpect(content().string(containsString("Your account was created")));
        mockMvc.perform(get("/login").param("passwordChanged", ""))
                .andExpect(content().string(containsString("Your password was changed")));
        mockMvc.perform(get("/login").param("expired", ""))
                .andExpect(content().string(containsString("Your session has ended")));
    }

    @Test
    void authenticatedUsersAreRedirectedAwayFromLoginAndRegister() throws Exception {
        when(accountService.currentAccount()).thenReturn(account());
        Principal principal = () -> "owner";

        mockMvc.perform(get("/login").principal(principal))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));
        mockMvc.perform(get("/register").principal(principal))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));
        mockMvc.perform(post("/register").principal(principal)
                        .param("username", "new-user")
                        .param("email", "new@example.test")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));
        verify(accountService, never()).register(any());
    }

    @Test
    void getRegisterRendersBlankFormFields() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("registerForm"))
                .andExpect(content().string(containsString("Create account")))
                .andExpect(content().string(containsString("action=\"/register\"")))
                .andExpect(content().string(containsString("id=\"register-username\"")))
                .andExpect(content().string(containsString("id=\"register-email\"")))
                .andExpect(content().string(containsString("id=\"register-password\"")))
                .andExpect(content().string(containsString("id=\"register-confirm-password\"")));
    }

    @Test
    void postRegisterCreatesAnAccountAndRedirectsToLogin() throws Exception {
        when(accountService.register(any(RegisterRequest.class))).thenReturn(account());

        mockMvc.perform(post("/register")
                        .param("username", "new-user")
                        .param("email", "new@example.test")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        ArgumentCaptor<RegisterRequest> request = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(accountService).register(request.capture());
        assertThat(request.getValue().username()).isEqualTo("new-user");
        assertThat(request.getValue().email()).isEqualTo("new@example.test");
        assertThat(request.getValue().password()).isEqualTo(PASSWORD);
    }

    @Test
    void postRegisterRerendersWithFieldErrorsForInvalidInputAndMismatchedPasswords() throws Exception {
        mockMvc.perform(post("/register")
                        .param("username", "ab")
                        .param("email", "not-an-email")
                        .param("password", "short")
                        .param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "username", "email", "password",
                        "confirmPassword"))
                .andExpect(content().string(containsString("Username must be 3-30 characters.")))
                .andExpect(content().string(containsString("Enter a valid email address.")))
                .andExpect(content().string(containsString("Passwords do not match.")))
                .andExpect(content().string(containsString("value=\"ab\"")));

        verify(accountService, never()).register(any());
    }

    @Test
    void postRegisterMapsDuplicateAccountErrorsBackToTheField() throws Exception {
        when(accountService.register(any(RegisterRequest.class)))
                .thenThrow(new DuplicateAccountException("username", "That username is already taken."));

        mockMvc.perform(post("/register")
                        .param("username", "taken")
                        .param("email", "taken@example.test")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "username"))
                .andExpect(content().string(containsString("That username is already taken.")));
    }

    @Test
    void postRegisterMapsServiceValidationErrorsToAGlobalError() throws Exception {
        when(accountService.register(any(RegisterRequest.class)))
                .thenThrow(new InvalidRequestException("email", "email must be a valid email address"));

        mockMvc.perform(post("/register")
                        .param("username", "new-user")
                        .param("email", "new@localhost")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("email must be a valid email address")));
    }

    private static AccountResponse account() {
        return new AccountResponse(ACCOUNT_ID, "new-user", "new@example.test", UserRole.USER, true,
                Instant.parse("2026-01-01T00:00:00Z"));
    }
}
