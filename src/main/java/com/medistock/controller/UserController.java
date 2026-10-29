package com.medistock.controller;

import com.medistock.dto.UserFormDto;
import com.medistock.model.Role;
import com.medistock.model.User;
import com.medistock.model.UserStatus;
import com.medistock.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/**
 * Controller restricted to Administrators for reviewing pending pharmacist registrations,
 * approving/rejecting accounts, and managing staff permissions.
 */
@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Display User Management dashboard with pending approval queue and registered accounts directory.
     */
    @GetMapping
    public String showUserManagement(Model model) {
        populateModel(model, new UserFormDto());
        return "users/index";
    }

    /**
     * Handle submission to create a new user directly from admin portal.
     */
    @PostMapping
    public String createUser(
            @Valid @ModelAttribute("userForm") UserFormDto userForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateModel(model, userForm);
            return "users/index";
        }

        try {
            User created = userService.createUser(userForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "User account '" + created.getUsername() + "' (" + created.getRole().getDisplayName() + ") created successfully.");
            return "redirect:/users";
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("duplicateUser", ex.getMessage());
            populateModel(model, userForm);
            return "users/index";
        }
    }

    /**
     * Approve a pending pharmacist registration request.
     */
    @PostMapping("/{id}/approve")
    public String approveRegistration(
            @PathVariable("id") Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            User approved = userService.approveUser(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Pharmacist account '" + approved.getUsername() + "' (" + approved.getFullName() + ") approved successfully! The user can now sign in.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/users";
    }

    /**
     * Reject a pending registration request.
     */
    @PostMapping("/{id}/reject")
    public String rejectRegistration(
            @PathVariable("id") Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            User rejected = userService.rejectUser(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Registration request for '" + rejected.getUsername() + "' has been rejected.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/users";
    }

    /**
     * Deactivate an active staff account with safeguards against self-lockout or removing the last admin.
     */
    @PostMapping("/{id}/deactivate")
    public String deactivateUser(
            @PathVariable("id") Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            User deactivated = userService.deactivateUser(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account '" + deactivated.getUsername() + "' has been deactivated.");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/users";
    }

    /**
     * Reactivate a disabled account.
     */
    @PostMapping("/{id}/activate")
    public String activateUser(
            @PathVariable("id") Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            User activated = userService.activateUser(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account '" + activated.getUsername() + "' has been reactivated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/users";
    }

    /**
     * Legacy toggle-status mapping for backward compatibility.
     */
    @PostMapping("/{id}/toggle-status")
    public String toggleUserStatus(
            @PathVariable("id") Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            User updated = userService.toggleUserStatus(id, principal.getName());
            String status = updated.getStatus() == UserStatus.ACTIVE ? "activated" : "deactivated";
            redirectAttributes.addFlashAttribute("successMessage",
                    "User '" + updated.getUsername() + "' has been " + status + ".");
        } catch (IllegalStateException | IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/users";
    }

    private void populateModel(Model model, UserFormDto formDto) {
        List<User> allUsers = userService.getAllUsers();
        List<User> pendingUsers = userService.getPendingUsers();

        model.addAttribute("users", allUsers);
        model.addAttribute("pendingUsers", pendingUsers);
        model.addAttribute("userForm", formDto);
        model.addAttribute("roles", Role.values());

        long activeCount = userService.countByStatus(UserStatus.ACTIVE);
        long pendingCount = userService.countByStatus(UserStatus.PENDING);
        long disabledCount = userService.countByStatus(UserStatus.DISABLED);

        model.addAttribute("totalUsers", allUsers.size());
        model.addAttribute("activeUsers", activeCount);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("disabledCount", disabledCount);
        model.addAttribute("pharmacistCount", userService.countByRole(Role.PHARMACIST));
        model.addAttribute("adminCount", userService.countByRole(Role.ADMIN));
    }
}
