package com.medistock.service;

import com.medistock.model.Medicine;
import com.medistock.repository.MedicineRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class MedicineServiceTest {

    @Autowired
    private MedicineService medicineService;

    @Autowired
    private MedicineRepository medicineRepository;

    @BeforeEach
    void setUp() {
        medicineRepository.deleteAll();
    }

    @Test
    @DisplayName("Should create and retrieve medicine by ID")
    void testCreateAndGetMedicine() {
        Medicine med = new Medicine("Ibuprofen 400mg", "BAT-IBU-01", 50,
                new BigDecimal("5.50"), LocalDate.now().plusMonths(6), 10);

        Medicine saved = medicineService.saveMedicine(med);

        assertNotNull(saved.getId());
        Optional<Medicine> found = medicineService.getMedicineById(saved.getId());
        assertTrue(found.isPresent());
        assertEquals("Ibuprofen 400mg", found.get().getName());
        assertEquals("BAT-IBU-01", found.get().getBatchNumber());
    }

    @Test
    @DisplayName("Should update existing medicine details")
    void testUpdateMedicine() {
        Medicine original = medicineService.saveMedicine(
                new Medicine("Amoxicillin 250mg", "BAT-AMX-01", 30, new BigDecimal("8.00"), LocalDate.now().plusMonths(3), 10));

        Medicine updatedPayload = new Medicine("Amoxicillin 500mg", "BAT-AMX-02", 45, new BigDecimal("10.50"), LocalDate.now().plusMonths(12), 15);

        Medicine updated = medicineService.updateMedicine(original.getId(), updatedPayload);

        assertEquals("Amoxicillin 500mg", updated.getName());
        assertEquals("BAT-AMX-02", updated.getBatchNumber());
        assertEquals(45, updated.getQuantity());
        assertEquals(new BigDecimal("10.50"), updated.getPrice());
        assertEquals(15, updated.getMinStockThreshold());
    }

    @Test
    @DisplayName("Should delete medicine by ID")
    void testDeleteMedicine() {
        Medicine med = medicineService.saveMedicine(
                new Medicine("Aspirin 100mg", "BAT-ASP-01", 100, new BigDecimal("3.00"), LocalDate.now().plusMonths(12), 20));

        Long id = med.getId();
        assertTrue(medicineService.getMedicineById(id).isPresent());

        medicineService.deleteMedicine(id);

        assertFalse(medicineService.getMedicineById(id).isPresent());
    }

    @Test
    @DisplayName("Should accurately calculate low-stock and out-of-stock items")
    void testLowStockAndOutOfStockCalculations() {
        LocalDate futureDate = LocalDate.now().plusMonths(10);

        // Low stock: quantity (5) <= minStockThreshold (10) and quantity > 0
        medicineService.saveMedicine(new Medicine("Med Low", "B1", 5, new BigDecimal("2.00"), futureDate, 10));

        // Out of stock: quantity == 0
        medicineService.saveMedicine(new Medicine("Med Out", "B2", 0, new BigDecimal("3.00"), futureDate, 10));

        // Normal stock: quantity (50) > minStockThreshold (10)
        medicineService.saveMedicine(new Medicine("Med Normal", "B3", 50, new BigDecimal("4.00"), futureDate, 10));

        assertEquals(3, medicineService.getTotalCount());
        assertEquals(1, medicineService.getLowStockCount());
        assertEquals(1, medicineService.getOutOfStockCount());

        List<Medicine> lowStockList = medicineService.getLowStockMedicines();
        assertEquals(1, lowStockList.size());
        assertEquals("Med Low", lowStockList.get(0).getName());
    }

    @Test
    @DisplayName("Should accurately calculate expired and expiring-soon (90 days) items")
    void testExpiryCalculations() {
        LocalDate today = LocalDate.now();

        // Expired (10 days ago)
        medicineService.saveMedicine(new Medicine("Med Expired", "E1", 20, new BigDecimal("5.00"), today.minusDays(10), 10));

        // Expiring soon (30 days from now <= 90 days)
        medicineService.saveMedicine(new Medicine("Med Expiring Soon", "E2", 30, new BigDecimal("6.00"), today.plusDays(30), 10));

        // Expiring in exactly 90 days (boundary case <= 90 days)
        medicineService.saveMedicine(new Medicine("Med Expiring Boundary", "E3", 25, new BigDecimal("7.00"), today.plusDays(90), 10));

        // Valid far future (180 days from now > 90 days)
        medicineService.saveMedicine(new Medicine("Med Valid", "E4", 40, new BigDecimal("8.00"), today.plusDays(180), 10));

        assertEquals(4, medicineService.getTotalCount());
        assertEquals(1, medicineService.getExpiredCount());
        assertEquals(2, medicineService.getExpiringSoonCount());

        List<Medicine> expiredList = medicineService.getExpiredMedicines();
        assertEquals(1, expiredList.size());
        assertEquals("Med Expired", expiredList.get(0).getName());

        List<Medicine> expiringSoonList = medicineService.getExpiringSoonMedicines();
        assertEquals(2, expiringSoonList.size());
    }
}
