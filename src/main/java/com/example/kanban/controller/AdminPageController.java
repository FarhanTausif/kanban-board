package com.example.kanban.controller;

import com.example.kanban.dto.AccountRoleForm;
import com.example.kanban.dto.AccountStatusForm;
import com.example.kanban.exception.ForbiddenOperationException;
import com.example.kanban.model.UserRole;
import com.example.kanban.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

/**
 * Admin-only account management page. URL rules restrict {@code /admin/**} to ROLE_ADMIN; the service checks
 * the role again and enforces the self/last-admin guardrails.
 */
@Controller
public class AdminPageController {

    static final String STATUS_FORM = "accountStatusForm";
    static final String ROLE_FORM = "accountRoleForm";

    private final AccountService accountService;

    public AdminPageController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/admin/users")
    public String users(Model model) {
        model.addAttribute("accounts", accountService.listAccounts());
        model.addAttribute("roles", UserRole.values());
        return "admin-users";
    }

    @PostMapping("/admin/users/{accountId}/status")
    public String changeStatus(@PathVariable UUID accountId,
                               @Valid @ModelAttribute(STATUS_FORM) AccountStatusForm form,
                               BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("adminError", "Choose whether the account should be enabled.");
            return "redirect:/admin/users";
        }
        try {
            accountService.changeEnabled(accountId, form.enabled());
        } catch (ForbiddenOperationException exception) {
            redirect.addFlashAttribute("adminError", exception.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/{accountId}/role")
    public String changeRole(@PathVariable UUID accountId,
                             @Valid @ModelAttribute(ROLE_FORM) AccountRoleForm form,
                             BindingResult binding, RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("adminError", "Choose a valid role.");
            return "redirect:/admin/users";
        }
        try {
            accountService.changeRole(accountId, form.role());
        } catch (ForbiddenOperationException exception) {
            redirect.addFlashAttribute("adminError", exception.getMessage());
        }
        return "redirect:/admin/users";
    }
}
