package com.hardwarestore.pos.account;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping("/account/password")
    public String form() {
        return "account/password";
    }

    @PostMapping("/account/password")
    public String change(@RequestParam String currentPassword, @RequestParam String newPassword,
                         @RequestParam String confirmPassword, Principal principal, RedirectAttributes flash) {
        try {
            service.changePassword(principal.getName(), currentPassword, newPassword, confirmPassword);
            flash.addFlashAttribute("message", "Contraseña actualizada.");
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/account/password";
    }
}
