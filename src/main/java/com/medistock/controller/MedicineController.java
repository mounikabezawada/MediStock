package com.medistock.controller;

import com.medistock.model.Medicine;
import com.medistock.service.MedicineService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Controller handling user interactions for medicine inventory, alerts, and management.
 */
@Controller
@RequestMapping("/medicines")
public class MedicineController {

    private final MedicineService medicineService;

    @Autowired
    public MedicineController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    /**
     * Dashboard view displaying summary statistics, alerts, and inventory table.
     * Accessible by both Administrators and Pharmacists.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public String showDashboard(
            @RequestParam(name = "filter", required = false, defaultValue = "all") String filter,
            @RequestParam(name = "search", required = false) String search,
            Model model) {

        // KPI Summary Counts for Dashboard cards
        model.addAttribute("totalCount", medicineService.getTotalCount());
        model.addAttribute("lowStockCount", medicineService.getLowStockCount());
        model.addAttribute("outOfStockCount", medicineService.getOutOfStockCount());
        model.addAttribute("expiredCount", medicineService.getExpiredCount());
        model.addAttribute("expiringSoonCount", medicineService.getExpiringSoonCount());

        // Filtered or searched medicine list
        List<Medicine> medicines = medicineService.getMedicinesByFilter(filter, search);
        model.addAttribute("medicines", medicines);
        model.addAttribute("currentFilter", filter);
        model.addAttribute("currentSearch", search != null ? search : "");

        return "medicines/dashboard";
    }

    /**
     * Display form to add a new medicine.
     * Accessible only by Administrators.
     */
    @GetMapping("/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String showCreateForm(Model model) {
        model.addAttribute("medicine", new Medicine());
        model.addAttribute("isEdit", false);
        return "medicines/form";
    }

    /**
     * Handle submission for creating a new medicine record.
     * Accessible only by Administrators.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public String createMedicine(
            @Valid @ModelAttribute("medicine") Medicine medicine,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "medicines/form";
        }

        medicineService.saveMedicine(medicine);
        redirectAttributes.addFlashAttribute("successMessage",
                "Medicine '" + medicine.getName() + "' (Batch: " + medicine.getBatchNumber() + ") added successfully!");
        return "redirect:/medicines";
    }

    /**
     * Display form to edit an existing medicine.
     * Accessible by both Administrators and Pharmacists.
     */
    @GetMapping("/{id}/edit")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public String showEditForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        return medicineService.getMedicineById(id).map(medicine -> {
            model.addAttribute("medicine", medicine);
            model.addAttribute("isEdit", true);
            return "medicines/form";
        }).orElseGet(() -> {
            redirectAttributes.addFlashAttribute("errorMessage", "Medicine with ID " + id + " was not found.");
            return "redirect:/medicines";
        });
    }

    /**
     * Handle submission for updating an existing medicine record.
     * Accessible by both Administrators and Pharmacists.
     */
    @PostMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PHARMACIST')")
    public String updateMedicine(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("medicine") Medicine medicine,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "medicines/form";
        }

        try {
            medicineService.updateMedicine(id, medicine);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Medicine '" + medicine.getName() + "' updated successfully!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/medicines";
    }

    /**
     * Handle safe deletion of a medicine record via POST.
     * Accessible only by Administrators.
     */
    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteMedicine(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            medicineService.deleteMedicine(id);
            redirectAttributes.addFlashAttribute("successMessage", "Medicine record deleted successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/medicines";
    }
}
