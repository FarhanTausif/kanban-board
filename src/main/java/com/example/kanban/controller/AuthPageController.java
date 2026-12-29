package com.example.kanban.controller;

import com.example.kanban.dto.RegisterForm;
import com.example.kanban.exception.DuplicateAccountException;
import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;
import java.util.Objects;

/**
 * Public login and registration pages. Credential submission to {@code POST /login} is handled by Spring
 * Security's filter chain, not a controller; this controller only renders the forms and registers accounts.
 */
@Controller
public class AuthPageController {

    static final String REGISTER_FORM = "registerForm";

    private final AccountService accountService;

    public AuthPageController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/login")
    public String login(Principal principal) {
        return principal == null ? "login" : "redirect:/projects";
    }

    @GetMapping("/register")
    public String register(Principal principal, Model model) {
        if (principal != null) {
            return "redirect:/projects";
        }
        model.addAttribute(REGISTER_FORM, new RegisterForm("", "", "", ""));
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute(REGISTER_FORM) RegisterForm form, BindingResult binding,
                           Principal principal) {
        if (principal != null) {
            return "redirect:/projects";
        }
        if (!binding.hasFieldErrors("confirmPassword")
                && !Objects.equals(form.password(), form.confirmPassword())) {
            binding.rejectValue("confirmPassword", "mismatch", "Passwords do not match.");
        }
        if (binding.hasErrors()) {
            return "register";
        }
        try {
            accountService.register(form.toRequest());
        } catch (DuplicateAccountException exception) {
            binding.rejectValue(exception.getField(), "duplicate", exception.getMessage());
            return "register";
        } catch (IllegalArgumentException exception) {
            binding.reject("invalid", exception.getMessage());
            return "register";
        } catch (InvalidRequestException exception) {
            binding.rejectValue(exception.getField() == null ? "password" : exception.getField(),
                    "invalid", exception.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }
}
