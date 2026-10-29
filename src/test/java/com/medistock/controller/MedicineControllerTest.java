package com.medistock.controller;

import com.medistock.model.Medicine;
import com.medistock.service.MedicineService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MedicineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MedicineService medicineService;

    @Test
    @DisplayName("GET / should redirect to /medicines when authenticated")
    @WithMockUser(roles = "ADMIN")
    void testRootRedirect() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"));
    }

    @Test
    @DisplayName("GET /medicines should render dashboard with metrics for authenticated users")
    @WithMockUser(roles = "PHARMACIST")
    void testDashboardView() throws Exception {
        when(medicineService.getTotalCount()).thenReturn(10L);
        when(medicineService.getLowStockCount()).thenReturn(2L);
        when(medicineService.getExpiredCount()).thenReturn(1L);
        when(medicineService.getExpiringSoonCount()).thenReturn(3L);
        when(medicineService.getOutOfStockCount()).thenReturn(0L);
        when(medicineService.getMedicinesByFilter(any(), any())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/medicines"))
                .andExpect(status().isOk())
                .andExpect(view().name("medicines/dashboard"))
                .andExpect(model().attributeExists("totalCount"))
                .andExpect(model().attributeExists("lowStockCount"))
                .andExpect(model().attributeExists("expiredCount"))
                .andExpect(model().attributeExists("expiringSoonCount"))
                .andExpect(model().attributeExists("medicines"));
    }

    @Test
    @DisplayName("GET /medicines/new should render form for ADMIN")
    @WithMockUser(roles = "ADMIN")
    void testShowCreateForm() throws Exception {
        mockMvc.perform(get("/medicines/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("medicines/form"))
                .andExpect(model().attributeExists("medicine"))
                .andExpect(model().attribute("isEdit", false));
    }

    @Test
    @DisplayName("POST /medicines with valid data should save and redirect for ADMIN")
    @WithMockUser(roles = "ADMIN")
    void testCreateMedicineSuccess() throws Exception {
        when(medicineService.saveMedicine(any(Medicine.class))).thenAnswer(i -> i.getArgument(0));

        mockMvc.perform(post("/medicines")
                        .with(csrf())
                        .param("name", "Amoxicillin 500mg")
                        .param("batchNumber", "BAT-2024-99")
                        .param("quantity", "50")
                        .param("price", "12.50")
                        .param("expiryDate", LocalDate.now().plusMonths(6).toString())
                        .param("minStockThreshold", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(medicineService, times(1)).saveMedicine(any(Medicine.class));
    }

    @Test
    @DisplayName("POST /medicines with invalid data should show validation errors for ADMIN")
    @WithMockUser(roles = "ADMIN")
    void testCreateMedicineValidationFailure() throws Exception {
        // Blank name and negative quantity
        mockMvc.perform(post("/medicines")
                        .with(csrf())
                        .param("name", "")
                        .param("batchNumber", "")
                        .param("quantity", "-5")
                        .param("price", "-1.00")
                        .param("minStockThreshold", "-2"))
                .andExpect(status().isOk())
                .andExpect(view().name("medicines/form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasFieldErrors("medicine", "name", "batchNumber", "quantity", "price", "expiryDate", "minStockThreshold"));

        verify(medicineService, never()).saveMedicine(any(Medicine.class));
    }

    @Test
    @DisplayName("POST /medicines/{id}/delete should delete and redirect for ADMIN")
    @WithMockUser(roles = "ADMIN")
    void testDeleteMedicine() throws Exception {
        doNothing().when(medicineService).deleteMedicine(1L);

        mockMvc.perform(post("/medicines/1/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(medicineService, times(1)).deleteMedicine(1L);
    }
}
