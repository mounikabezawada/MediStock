package com.medistock.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller serving the pharmacy login view and redirecting active sessions.
 */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String showLoginPage(
            @RequestParam(value = "error", required = false) String error,
            @RequestParam(value = "logout", required = false) String logout,
            @RequestParam(value = "registered", required = false) String registered,
            Authentication authentication,
            Model model) {

        // Redirect active authenticated users directly to the dashboard
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/medicines";
        }

        if (error != null) {
            model.addAttribute("loginError", "Invalid username or password, or your account is pending approval / deactivated.");
        }

        if (logout != null) {
            model.addAttribute("logoutMessage", "You have been successfully signed out of MediStock.");
        }

        if (registered != null && !model.containsAttribute("registeredSuccess")) {
            model.addAttribute("registeredSuccess", "Your registration has been submitted and is pending administrator review and approval.");
        }

        return "login";
    }
}
