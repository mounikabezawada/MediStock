package com.medistock.controller;

import com.medistock.dto.RegistrationDto;
import com.medistock.model.User;
import com.medistock.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller handling public pharmacist registration and account submissions.
 */
@Controller
@RequestMapping("/register")
public class RegistrationController {

    private final UserService userService;

    @Autowired
    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Show the pharmacist registration form.
     */
    @GetMapping
    public String showRegistrationForm(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/medicines";
        }

        if (!model.containsAttribute("registrationDto")) {
            model.addAttribute("registrationDto", new RegistrationDto());
        }
        return "register";
    }

    /**
     * Process pharmacist registration request.
     */
    @PostMapping
    public String processRegistration(
            @Valid @ModelAttribute("registrationDto") RegistrationDto registrationDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Validate password confirmation
        if (registrationDto.getPassword() != null && registrationDto.getConfirmPassword() != null
                && !registrationDto.getPassword().equals(registrationDto.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "error.confirmPassword", "Passwords do not match");
        }

        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            User registered = userService.registerPharmacist(registrationDto);
            redirectAttributes.addFlashAttribute("registeredSuccess",
                    "Thank you, " + registered.getFullName() + "! Your registration was received. Your account is currently pending administrator approval before you can sign in.");
            return "redirect:/login?registered=true";
        } catch (IllegalArgumentException ex) {
            String message = ex.getMessage();
            if (message.toLowerCase().contains("username")) {
                bindingResult.rejectValue("username", "error.username", message);
            } else if (message.toLowerCase().contains("email")) {
                bindingResult.rejectValue("email", "error.email", message);
            } else if (message.toLowerCase().contains("password")) {
                bindingResult.rejectValue("password", "error.password", message);
            } else {
                bindingResult.reject("registrationError", message);
            }
            return "register";
        }
    }
}
