package com.example.kanban.controller;

import com.example.kanban.model.User;
import com.example.kanban.repository.UserRepository;
import com.example.kanban.support.AccountFixture;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static com.example.kanban.support.TestCsrf.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * End-to-end security flows over the real filter chain, controllers, services, repositories, and database:
 * form login with username/email, CSRF cookies/header/forms, session invalidation, logout, admin account
 * management, and role/membership-scoped access isolation. The test transaction rolls back every seeded account.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final UUID ADMIN_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID TARGET_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID DISABLED_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000003");
    private static final String PASSWORD = AccountFixture.DEFAULT_PASSWORD;
    private static final String NEW_PASSWORD = "another-strong-passphrase";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SessionRegistry sessionRegistry;

    @BeforeEach
    void seedOwner() {
        AccountFixture.insert(jdbcTemplate, AccountFixture.DEFAULT_USER_ID, AccountFixture.DEFAULT_USERNAME,
                AccountFixture.DEFAULT_EMAIL, "PROJECT_MANAGER", true);
    }

    @AfterEach
    void clearRegisteredSessions() {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            for (SessionInformation information : sessionRegistry.getAllSessions(principal, false)) {
                information.expireNow();
                sessionRegistry.removeSessionInformation(information.getSessionId());
            }
        }
    }

    @Test
    void publicPagesAndAssetsLoadWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Sign in")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("name=\"username\"")));
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("Create account")));
        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/js/app.js"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedPagesRedirectAnonymousUsersToLoginAndApiReturns401() throws Exception {
        for (String path : List.of("/projects", "/account", "/admin/users")) {
            mockMvc.perform(get(path))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login"));
        }
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/unauthorized"));
    }

    @Test
    void loginWorksWithUsernameAndEmailCaseInsensitivelyUsingTheHiddenFormToken() throws Exception {
        MvcResult loginPage = mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andReturn();
        String html = loginPage.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html);
        assertThat(matcher.find()).as("Thymeleaf must inject the hidden CSRF token into the login form").isTrue();
        Cookie csrfCookie = loginPage.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();
        assertThat(csrfCookie.isHttpOnly()).isFalse();

        MockHttpSession initialSession = new MockHttpSession();
        String initialSessionId = initialSession.getId();
        MvcResult login = mockMvc.perform(post("/login")
                        .session(initialSession)
                        .with(request -> {
                            request.setRequestedSessionId(initialSessionId);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .cookie(csrfCookie)
                        .param("_csrf", matcher.group(1))
                        .param("username", "OWNER")
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getId()).isNotEqualTo(initialSessionId);

        mockMvc.perform(get("/projects").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("All projects")))
                .andExpect(content().string(containsString(AccountFixture.DEFAULT_USERNAME)))
                .andExpect(content().string(containsString("Log out")));

        mockMvc.perform(get("/login").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));

        MockHttpSession emailSession = login("  OwNeR@Example.TEST  ", PASSWORD);
        mockMvc.perform(get("/projects").session(emailSession))
                .andExpect(status().isOk());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", AccountFixture.DEFAULT_USERNAME)
                        .param("password", "wrong-password-here"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void loginRejectsDisabledAccount() throws Exception {
        AccountFixture.insert(jdbcTemplate, DISABLED_ID, "disabled", "disabled@example.test", "USER", false);

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "disabled")
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void loginRejectsUnknownUser() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "nobody")
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void loginRejectsMissingCsrfToken() throws Exception {
        mockMvc.perform(post("/login")
                        .param("username", AccountFixture.DEFAULT_USERNAME)
                        .param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutInvalidatesTheSessionAndRequiresLoginAgain() throws Exception {
        MockHttpSession session = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);
        mockMvc.perform(get("/projects").session(session))
                .andExpect(status().isOk());

        MvcResult logout = mockMvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"))
                .andReturn();

        assertThat(session.isInvalid()).isTrue();
        mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("You have been signed out")));
        mockMvc.perform(get("/projects"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        assertThat(logout.getResponse().getContentAsString()).isEmpty();
    }

    @Test
    void apiRequestsUseTheXsrfCookieAndHeaderWithoutASessionCsrfParameter() throws Exception {
        MockHttpSession session = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);

        MvcResult projects = mockMvc.perform(get("/api/v1/projects").session(session))
                .andExpect(status().isOk())
                .andReturn();
        Cookie csrfCookie = projects.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();
        assertThat(csrfCookie.isHttpOnly()).isFalse();

        mockMvc.perform(post("/api/v1/projects")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Cookie CSRF\", \"projectPrefix\": \"COOKIE\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/projects/")));

        mockMvc.perform(post("/api/v1/projects")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", "wrong-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Bad CSRF\", \"projectPrefix\": \"BADCSRF\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://kanban.example/errors/forbidden"));
    }

    @Test
    void registrationPersistsABcryptHashAndAllowsLoginAndEmailChange() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "NewUser")
                        .param("email", "New.User@Example.TEST")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        User registered = userRepository.findByUsernameIgnoreCase("newuser").orElseThrow();
        assertThat(registered.getUsername()).isEqualTo("NewUser");
        assertThat(registered.getEmail()).isEqualTo("new.user@example.test");
        assertThat(registered.getRole().name()).isEqualTo("USER");
        assertThat(registered.isEnabled()).isTrue();
        String hash = userRepository.findCredentialsById(registered.getId())
                .orElseThrow().getPasswordHash();
        assertThat(hash).startsWith("$2").isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();

        mockMvc.perform(post("/register").with(csrf())
                        .param("username", "NEWUSER")
                        .param("email", "another@example.test")
                        .param("password", PASSWORD)
                        .param("confirmPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("That username is already taken.")));

        MockHttpSession session = login("NEW.USER@example.test", PASSWORD);
        mockMvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("new.user@example.test")));

        mockMvc.perform(post("/account/email").session(session).with(csrf())
                        .param("email", "Changed@Example.TEST"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account?updated"));

        assertThat(userRepository.findByUsernameIgnoreCase("newuser")
                .orElseThrow().getEmail()).isEqualTo("changed@example.test");
        mockMvc.perform(get("/account").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("changed@example.test")));
        MockHttpSession refreshed = login("CHANGED@example.test", PASSWORD);
        mockMvc.perform(get("/account").session(refreshed))
                .andExpect(status().isOk());
    }

    @Test
    void passwordChangeSignsOutEverySessionAndSwitchesToTheNewPassword() throws Exception {
        AccountFixture.insert(jdbcTemplate, ADMIN_ID, "admin", "admin@example.test", "ADMIN", true);
        MockHttpSession first = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);
        MockHttpSession second = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);

        mockMvc.perform(post("/account/password").session(first).with(csrf())
                        .param("currentPassword", PASSWORD)
                        .param("newPassword", NEW_PASSWORD)
                        .param("confirmPassword", NEW_PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?passwordChanged"));

        assertThat(first.isInvalid()).isTrue();
        mockMvc.perform(get("/projects").session(second))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?expired"));

        String hash = userRepository.findCredentialsById(AccountFixture.DEFAULT_USER_ID)
                .orElseThrow().getPasswordHash();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, hash)).isTrue();
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isFalse();

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", AccountFixture.DEFAULT_USERNAME)
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
        MockHttpSession newSession = login(AccountFixture.DEFAULT_USERNAME, NEW_PASSWORD);
        mockMvc.perform(get("/projects").session(newSession))
                .andExpect(status().isOk());
    }

    @Test
    void adminsManageAccountsWhileRegularUsersAreForbiddenFromTheAdminArea() throws Exception {
        AccountFixture.insert(jdbcTemplate, ADMIN_ID, "admin", "admin@example.test", "ADMIN", true);
        AccountFixture.insert(jdbcTemplate, TARGET_ID, "target", "target@example.test", "USER", true);
        MockHttpSession ownerSession = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);
        MockHttpSession adminSession = login("admin", PASSWORD);
        MockHttpSession targetSession = login("target", PASSWORD);

        mockMvc.perform(get("/admin/users").session(ownerSession).accept(MediaType.TEXT_HTML))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/users/{id}/status", TARGET_ID).session(ownerSession).with(csrf())
                        .param("enabled", "false"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/users").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("target@example.test")))
                .andExpect(content().string(containsString(AccountFixture.DEFAULT_EMAIL)))
                .andExpect(content().string(not(containsString("password_hash"))));

        mockMvc.perform(post("/admin/users/{id}/status", TARGET_ID).session(adminSession).with(csrf())
                        .param("enabled", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        assertThat(userRepository.findById(TARGET_ID).orElseThrow().isEnabled()).isFalse();
        mockMvc.perform(get("/projects").session(targetSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?expired"));
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "target")
                        .param("password", PASSWORD))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(post("/admin/users/{id}/status", ADMIN_ID).session(adminSession).with(csrf())
                        .param("enabled", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("adminError", containsString("own account")));
        assertThat(userRepository.findById(ADMIN_ID).orElseThrow().isEnabled()).isTrue();

        MockHttpSession secondAdminSession = login("admin", PASSWORD);
        mockMvc.perform(post("/admin/users/{id}/role", TARGET_ID).session(secondAdminSession).with(csrf())
                        .param("role", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));
        assertThat(userRepository.findById(TARGET_ID).orElseThrow().getRole().name()).isEqualTo("ADMIN");

        mockMvc.perform(post("/admin/users/{id}/status", TARGET_ID).session(secondAdminSession).with(csrf())
                        .param("enabled", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));
        MockHttpSession promotedSession = login("target", PASSWORD);
        mockMvc.perform(get("/admin/users").session(promotedSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Users")));
    }

    private MockHttpSession login(String identifier, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", identifier)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).as("login must create a session").isNotNull();
        return session;
    }
}
