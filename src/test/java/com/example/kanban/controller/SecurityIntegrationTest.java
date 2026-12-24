package com.example.kanban.controller;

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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static com.example.kanban.support.TestCsrf.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * End-to-end security flows over the real filter chain, controllers, services, repositories, and database:
 * form login with username and email, CSRF cookies/header/forms, session invalidation, logout, and strict
 * owner isolation on pages. The test transaction rolls back every seeded account.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final UUID OTHER_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID DISABLED_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000003");
    private static final String PASSWORD = AccountFixture.DEFAULT_PASSWORD;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SessionRegistry sessionRegistry;

    @BeforeEach
    void seedOwner() {
        AccountFixture.insert(jdbcTemplate);
        AccountFixture.insert(jdbcTemplate, OTHER_ID, "other", "other@example.test", "USER", true);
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
                .andExpect(content().string(containsString("All projects")));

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
    void ownersCannotOpenEachOthersProjectPages() throws Exception {
        MockHttpSession ownerSession = login(AccountFixture.DEFAULT_USERNAME, PASSWORD);
        MvcResult created = mockMvc.perform(post("/api/v1/projects")
                        .session(ownerSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Private board\", \"projectPrefix\": \"PRIV\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        String projectId = location.substring(location.lastIndexOf('/') + 1);

        MockHttpSession otherSession = login("other", PASSWORD);
        mockMvc.perform(get("/projects/{projectId}/board", projectId).session(otherSession))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
        mockMvc.perform(get("/projects/{projectId}/board", projectId).session(ownerSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Private board")));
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
