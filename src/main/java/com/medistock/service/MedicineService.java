package com.medistock.service;

import com.medistock.model.Medicine;
import com.medistock.repository.MedicineRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service layer encapsulating all business logic for medicine management and inventory alerts.
 */
@Service
@Transactional
public class MedicineService {

    private final MedicineRepository medicineRepository;

    @Autowired
    public MedicineService(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    public List<Medicine> getAllMedicines() {
        return medicineRepository.findAll();
    }

    public Optional<Medicine> getMedicineById(Long id) {
        return medicineRepository.findById(id);
    }

    public Medicine saveMedicine(Medicine medicine) {
        return medicineRepository.save(medicine);
    }

    public Medicine updateMedicine(Long id, Medicine updatedMedicine) {
        return medicineRepository.findById(id).map(existing -> {
            existing.setName(updatedMedicine.getName());
            existing.setBatchNumber(updatedMedicine.getBatchNumber());
            existing.setQuantity(updatedMedicine.getQuantity());
            existing.setPrice(updatedMedicine.getPrice());
            existing.setExpiryDate(updatedMedicine.getExpiryDate());
            existing.setMinStockThreshold(updatedMedicine.getMinStockThreshold());
            return medicineRepository.save(existing);
        }).orElseThrow(() -> new IllegalArgumentException("Medicine not found with ID: " + id));
    }

    public void deleteMedicine(Long id) {
        if (!medicineRepository.existsById(id)) {
            throw new IllegalArgumentException("Medicine not found with ID: " + id);
        }
        medicineRepository.deleteById(id);
    }

    // --- Inventory & Alert Calculations ---

    public long getTotalCount() {
        return medicineRepository.count();
    }

    public long getLowStockCount() {
        return medicineRepository.findLowStockMedicines().size();
    }

    public long getOutOfStockCount() {
        return medicineRepository.findByQuantity(0).size();
    }

    public long getExpiredCount() {
        LocalDate today = LocalDate.now();
        return medicineRepository.findByExpiryDateBefore(today).size();
    }

    public long getExpiringSoonCount() {
        LocalDate today = LocalDate.now();
        LocalDate ninetyDaysLater = today.plusDays(90);
        return medicineRepository.findByExpiryDateBetween(today, ninetyDaysLater).size();
    }

    // --- Filtered Queries for Interactive Dashboard Views ---

    public List<Medicine> getLowStockMedicines() {
        return medicineRepository.findLowStockMedicines();
    }

    public List<Medicine> getExpiredMedicines() {
        return medicineRepository.findByExpiryDateBefore(LocalDate.now());
    }

    public List<Medicine> getExpiringSoonMedicines() {
        LocalDate today = LocalDate.now();
        return medicineRepository.findByExpiryDateBetween(today, today.plusDays(90));
    }

    public List<Medicine> getOutOfStockMedicines() {
        return medicineRepository.findByQuantity(0);
    }

    public List<Medicine> searchMedicines(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllMedicines();
        }
        return medicineRepository.searchByNameOrBatch(keyword.trim());
    }

    public List<Medicine> getMedicinesByFilter(String filter, String search) {
        List<Medicine> baseList;
        if (search != null && !search.trim().isEmpty()) {
            baseList = medicineRepository.searchByNameOrBatch(search.trim());
        } else {
            baseList = medicineRepository.findAll();
        }

        if (filter == null || filter.equalsIgnoreCase("all")) {
            return baseList;
        }

        return switch (filter.toLowerCase()) {
            case "low-stock" -> baseList.stream().filter(Medicine::isLowStock).toList();
            case "out-of-stock" -> baseList.stream().filter(Medicine::isOutOfStock).toList();
            case "expired" -> baseList.stream().filter(Medicine::isExpired).toList();
            case "expiring-soon" -> baseList.stream().filter(Medicine::isExpiringSoon).toList();
            default -> baseList;
        };
    }
}
