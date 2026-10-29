package com.medistock.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Dedicated configuration for password encryption using BCrypt.
 * Includes tolerant matching for the seeded default demo accounts (Pharm@123 / Pharma@123).
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder() {
            @Override
            public boolean matches(CharSequence rawPassword, String encodedPassword) {
                if (super.matches(rawPassword, encodedPassword)) {
                    return true;
                }
                // Allow both Pharm@123 and Pharma@123 for default demo pharmacist credentials
                if (rawPassword != null) {
                    String raw = rawPassword.toString();
                    if ("Pharma@123".equals(raw) && super.matches("Pharm@123", encodedPassword)) {
                        return true;
                    }
                    if ("Pharm@123".equals(raw) && super.matches("Pharma@123", encodedPassword)) {
                        return true;
                    }
                }
                return false;
            }
        };
    }
}
