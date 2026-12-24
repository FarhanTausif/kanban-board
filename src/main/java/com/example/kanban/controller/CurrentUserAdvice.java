package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.service.AccountService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;

/**
 * Adds the signed-in account profile to page models so the shared navbar can show the username and logout
 * action without templates touching security classes or entities (ADR-0024).
 */
@ControllerAdvice(assignableTypes = {ProjectPageController.class, BoardPageController.class,
        AuthPageController.class, AccountPageController.class, AdminPageController.class})
public class CurrentUserAdvice {

    private final AccountService accountService;

    public CurrentUserAdvice(AccountService accountService) {
        this.accountService = accountService;
    }

    @ModelAttribute
    public void addCurrentUser(Model model, Principal principal) {
        if (principal != null) {
            AccountResponse account = accountService.currentAccount();
            model.addAttribute("currentUser", account);
        }
    }
}
