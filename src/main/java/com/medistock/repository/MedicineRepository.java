package com.medistock.repository;

import com.medistock.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA Repository for Medicine operations.
 */
@Repository
public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    // Find medicines expired before a specific date
    List<Medicine> findByExpiryDateBefore(LocalDate date);

    // Find medicines expiring between start and end dates
    List<Medicine> findByExpiryDateBetween(LocalDate startDate, LocalDate endDate);

    // Find low-stock medicines (quantity <= threshold and quantity > 0)
    @Query("SELECT m FROM Medicine m WHERE m.quantity <= m.minStockThreshold AND m.quantity > 0")
    List<Medicine> findLowStockMedicines();

    // Find out-of-stock medicines (quantity = 0)
    List<Medicine> findByQuantity(Integer quantity);

    // Keyword search on name or batch number
    @Query("SELECT m FROM Medicine m WHERE LOWER(m.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(m.batchNumber) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Medicine> searchByNameOrBatch(@Param("keyword") String keyword);
}
