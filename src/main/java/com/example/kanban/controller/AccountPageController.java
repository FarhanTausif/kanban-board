package com.example.kanban.controller;

import com.example.kanban.dto.AccountResponse;
import com.example.kanban.dto.ChangePasswordForm;
import com.example.kanban.dto.ChangePasswordRequest;
import com.example.kanban.dto.EmailForm;
import com.example.kanban.dto.UpdateEmailRequest;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Objects;

/**
 * Self-service profile page: view account details, change email, and change password. A successful password
 * change invalidates the current session and requires signing in again.
 */
@Controller
public class AccountPageController {

    static final String EMAIL_FORM = "emailForm";
    static final String PASSWORD_FORM = "changePasswordForm";

    private final AccountService accountService;

    public AccountPageController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/account")
    public String account(Model model) {
        return renderAccount(model);
    }

    @PostMapping("/account/email")
    public String updateEmail(@Valid @ModelAttribute(EMAIL_FORM) EmailForm form, BindingResult binding,
                              Model model) {
        if (binding.hasErrors()) {
            return renderAccount(model);
        }
        try {
            accountService.updateEmail(new UpdateEmailRequest(form.email()));
        } catch (DuplicateAccountException exception) {
            binding.rejectValue("email", "duplicate", exception.getMessage());
            return renderAccount(model);
        } catch (IllegalArgumentException exception) {
            binding.rejectValue("email", "invalid", exception.getMessage());
            return renderAccount(model);
        }
        return "redirect:/account?updated";
    }

    @PostMapping("/account/password")
    public String changePassword(@Valid @ModelAttribute(PASSWORD_FORM) ChangePasswordForm form,
                                 BindingResult binding, Model model, HttpServletRequest request) {
        if (!binding.hasFieldErrors("confirmPassword")
                && !Objects.equals(form.newPassword(), form.confirmPassword())) {
            binding.rejectValue("confirmPassword", "mismatch", "Passwords do not match.");
        }
        if (binding.hasErrors()) {
            return renderAccount(model);
        }
        try {
            accountService.changePassword(form.toRequest());
        } catch (IllegalArgumentException exception) {
            String field = exception.getMessage() != null
                    && exception.getMessage().startsWith("Current password")
                    ? "currentPassword"
                    : "newPassword";
            binding.rejectValue(field, "invalid", exception.getMessage());
            return renderAccount(model);
        } catch (InvalidRequestException exception) {
            String field = "password".equals(exception.getField()) ? "newPassword" : exception.getField();
            binding.rejectValue(field, "invalid", exception.getMessage());
            return renderAccount(model);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login?passwordChanged";
    }

    private String renderAccount(Model model) {
        AccountResponse account = accountService.currentAccount();
        model.addAttribute("account", account);
        if (!model.containsAttribute(EMAIL_FORM)) {
            model.addAttribute(EMAIL_FORM, new EmailForm(account.email()));
        }
        if (!model.containsAttribute(PASSWORD_FORM)) {
            model.addAttribute(PASSWORD_FORM, new ChangePasswordForm("", "", ""));
        }
        return "account";
    }
}
