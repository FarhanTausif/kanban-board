package com.example.kanban.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import java.security.Principal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(AuthPageController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthPageControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getLoginRendersTheSignInFormAndStatusMessages() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Sign in")))
                .andExpect(content().string(containsString("action=\"/login\"")))
                .andExpect(content().string(containsString("name=\"username\"")))
                .andExpect(content().string(containsString("name=\"password\"")));

        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(content().string(containsString("Invalid username/email or password")));
        mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(content().string(containsString("You have been signed out")));
        mockMvc.perform(get("/login").param("expired", ""))
                .andExpect(content().string(containsString("Your session has ended")));
    }

    @Test
    void authenticatedUsersAreRedirectedAwayFromLogin() throws Exception {
        Principal principal = () -> "owner";

        mockMvc.perform(get("/login").principal(principal))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/projects"));
    }
}
