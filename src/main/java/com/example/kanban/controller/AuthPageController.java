package com.example.kanban.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

/**
 * Public sign-in page. Credential submission to {@code POST /login} is handled by Spring Security's filter
 * chain, not a controller; this controller only renders the form.
 */
@Controller
public class AuthPageController {

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal == null ? "login" : "redirect:/projects";
    }
}
