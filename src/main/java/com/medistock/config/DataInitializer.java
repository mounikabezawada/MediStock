package com.medistock.config;

import com.medistock.model.Medicine;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.UserRepository;
import com.medistock.model.Role;
import com.medistock.model.UserStatus;
import com.medistock.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Initializes sample inventory data and secure initial administrator and pharmacist accounts.
 */
@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner initDatabase(MedicineRepository repository, UserService userService, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Secure Bootstrap: Seed initial administrator only if no admin accounts exist
            if (userService.countByRole(Role.ADMIN) == 0) {
                logger.info("No administrator found. Bootstrapping primary administrator account...");

                userService.registerInitialUser(
                        "admin",
                        "Admin@123",
                        "System Administrator",
                        "admin@medistock.com",
                        Role.ADMIN,
                        UserStatus.ACTIVE
                );
                logger.info("Primary administrator bootstrapped successfully.");
            }

            // Seed sample active pharmacist or restore to ACTIVE with standard password
            userRepository.findByUsernameIgnoreCase("pharmacist").ifPresentOrElse(
                    u -> {
                        u.setStatus(UserStatus.ACTIVE);
                        u.setActive(true);
                        u.setPassword(passwordEncoder.encode("Pharm@123"));
                        userRepository.save(u);
                        logger.info("Restored default 'pharmacist' account status to ACTIVE and verified password.");
                    },
                    () -> {
                        userService.registerInitialUser(
                                "pharmacist",
                                "Pharm@123",
                                "Sarah Jenkins (RPh)",
                                "pharmacist@medistock.com",
                                Role.PHARMACIST,
                                UserStatus.ACTIVE
                        );
                    }
            );

            // Seed sample medicines if table is empty
            if (repository.count() == 0) {
                logger.info("Database is empty. Populating demonstration medicines...");

                LocalDate today = LocalDate.now();

                List<Medicine> demoMedicines = List.of(
                        new Medicine("Paracetamol 500mg", "BAT-2024-001", 15, new BigDecimal("4.50"), today.plusMonths(12), 20), // Low stock
                        new Medicine("Amoxicillin 500mg", "BAT-2024-002", 120, new BigDecimal("12.75"), today.plusMonths(18), 30), // In stock
                        new Medicine("Ibuprofen 400mg", "BAT-2023-045", 40, new BigDecimal("6.20"), today.plusDays(25), 15), // Expiring soon (<90 days)
                        new Medicine("Azithromycin 250mg", "BAT-2023-010", 25, new BigDecimal("18.00"), today.minusDays(15), 10), // Expired
                        new Medicine("Cetirizine 10mg", "BAT-2024-008", 0, new BigDecimal("3.10"), today.plusMonths(8), 25), // Out of stock
                        new Medicine("Metformin 500mg", "BAT-2024-015", 85, new BigDecimal("8.90"), today.plusMonths(14), 20), // In stock
                        new Medicine("Omeprazole 20mg", "BAT-2023-088", 8, new BigDecimal("14.50"), today.plusDays(60), 15) // Low stock & Expiring soon
                );

                repository.saveAll(demoMedicines);
                logger.info("Sample medicines seeded successfully. Total records: {}", repository.count());
            } else {
                logger.info("Database already contains data ({} records). Skipping medicine seeder.", repository.count());
            }
        };
    }
}
