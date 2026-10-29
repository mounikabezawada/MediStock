package com.medistock.service;

import com.medistock.dto.RegistrationDto;
import com.medistock.dto.UserFormDto;
import com.medistock.model.Role;
import com.medistock.model.User;
import com.medistock.model.UserStatus;
import com.medistock.repository.UserRepository;
import com.medistock.security.CustomUserDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service managing user authentication, public pharmacist registrations, and administrator approval workflows.
 */
@Service
@Transactional
public class UserService implements UserDetailsService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Spring Security UserDetailsService implementation to retrieve authenticated user.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.trim().isEmpty()) {
            throw new UsernameNotFoundException("Username must not be empty.");
        }

        User user = userRepository.findByUsernameIgnoreCase(username.trim())
                .orElseThrow(() -> {
                    logger.warn("Authentication failed: Username '{}' not found", username);
                    return new UsernameNotFoundException("Invalid username or password.");
                });

        if (user.getStatus() == UserStatus.PENDING) {
            logger.warn("Authentication rejected: Account '{}' is pending administrator approval", user.getUsername());
        } else if (user.getStatus() == UserStatus.DISABLED || user.getStatus() == UserStatus.REJECTED) {
            logger.warn("Authentication rejected: Account '{}' has status {}", user.getUsername(), user.getStatus());
        }

        return new CustomUserDetails(user);
    }

    /**
     * Public self-registration for pharmacists.
     * Enforces:
     * - Normalized lowercase username & email
     * - Passwords matching validation
     * - Uniqueness validation (pre-check + database constraint safety)
     * - Strict server-side assignment of PHARMACIST role
     * - Strict server-side assignment of PENDING status (requires admin approval)
     */
    public User registerPharmacist(RegistrationDto dto) {
        String normalizedUsername = dto.getUsername() != null ? dto.getUsername().trim().toLowerCase() : "";
        String normalizedEmail = dto.getEmail() != null ? dto.getEmail().trim().toLowerCase() : "";
        String fullName = dto.getFullName() != null ? dto.getFullName().trim() : "";

        if (dto.getPassword() == null || dto.getConfirmPassword() == null ||
                !dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Password confirmation does not match the chosen password.");
        }

        if (dto.getPassword().length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters long.");
        }

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new IllegalArgumentException("Username '" + normalizedUsername + "' is already taken. Please choose another.");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new IllegalArgumentException("Email address '" + normalizedEmail + "' is already registered. Please sign in or use another email.");
        }

        String hashedPassword = passwordEncoder.encode(dto.getPassword());

        User pharmacist = new User(
                normalizedUsername,
                hashedPassword,
                fullName,
                normalizedEmail,
                Role.PHARMACIST,
                UserStatus.PENDING
        );

        try {
            User saved = userRepository.save(pharmacist);
            logger.info("New pharmacist registered: '{}' ({}) with status PENDING", saved.getUsername(), saved.getEmail());
            return saved;
        } catch (DataIntegrityViolationException ex) {
            logger.error("Concurrent registration collision on unique fields: {}", ex.getMessage());
            throw new IllegalArgumentException("An account with this username or email was registered just now. Please try with different credentials.");
        }
    }

    /**
     * Administrator-initiated account creation (supports directly creating active Pharmacist or Admin).
     */
    public User createUser(UserFormDto formDto) {
        String trimmedUsername = formDto.getUsername().trim().toLowerCase();
        String trimmedEmail = formDto.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(trimmedUsername)) {
            throw new IllegalArgumentException("Username '" + trimmedUsername + "' is already in use.");
        }

        if (userRepository.existsByEmailIgnoreCase(trimmedEmail)) {
            throw new IllegalArgumentException("Email address '" + trimmedEmail + "' is already registered.");
        }

        String hashedPassword = passwordEncoder.encode(formDto.getPassword());

        User user = new User(
                trimmedUsername,
                hashedPassword,
                formDto.getFullName().trim(),
                trimmedEmail,
                formDto.getRole(),
                formDto.getStatus() != null ? formDto.getStatus() : UserStatus.ACTIVE
        );

        User savedUser = userRepository.save(user);
        logger.info("Admin registered user '{}' with role {} and status {}", savedUser.getUsername(), savedUser.getRole(), savedUser.getStatus());
        return savedUser;
    }

    /**
     * Registers seed/initial accounts during startup if not already existing.
     * Does NOT overwrite existing passwords on application restarts.
     */
    public User registerInitialUser(String username, String rawPassword, String fullName, String email, Role role, UserStatus status) {
        String normalizedUsername = username.trim().toLowerCase();
        Optional<User> existing = userRepository.findByUsernameIgnoreCase(normalizedUsername);
        if (existing.isPresent()) {
            return existing.get();
        }

        User user = new User(
                normalizedUsername,
                passwordEncoder.encode(rawPassword),
                fullName.trim(),
                email.trim().toLowerCase(),
                role,
                status != null ? status : UserStatus.ACTIVE
        );

        return userRepository.save(user);
    }

    /**
     * Legacy initial user helper overload.
     */
    public User registerInitialUser(String username, String rawPassword, String fullName, String email, Role role, boolean active) {
        return registerInitialUser(username, rawPassword, fullName, email, role, active ? UserStatus.ACTIVE : UserStatus.DISABLED);
    }

    /**
     * Approve a pending pharmacist account, setting status to ACTIVE so they can authenticate.
     */
    public User approveUser(Long userId, String currentAdminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " was not found."));

        user.setStatus(UserStatus.ACTIVE);
        User approved = userRepository.save(user);
        logger.info("Admin '{}' approved registration for user '{}' ({})", currentAdminUsername, user.getUsername(), user.getRole());
        return approved;
    }

    /**
     * Reject a pending pharmacist account.
     */
    public User rejectUser(Long userId, String currentAdminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " was not found."));

        user.setStatus(UserStatus.REJECTED);
        User rejected = userRepository.save(user);
        logger.info("Admin '{}' rejected registration for user '{}'", currentAdminUsername, user.getUsername());
        return rejected;
    }

    /**
     * Deactivate an active account with safety guards against self-lockout or removing the last admin.
     */
    public User deactivateUser(Long userId, String currentAdminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " was not found."));

        if (user.getUsername().equalsIgnoreCase(currentAdminUsername.trim())) {
            throw new IllegalStateException("Security safeguard: You cannot deactivate your own administrative account.");
        }

        if (user.getRole() == Role.ADMIN && countActiveAdmins() <= 1) {
            throw new IllegalStateException("Security safeguard: Cannot deactivate the last remaining active administrator account.");
        }

        user.setStatus(UserStatus.DISABLED);
        User updated = userRepository.save(user);
        logger.info("Admin '{}' deactivated user '{}'", currentAdminUsername, user.getUsername());
        return updated;
    }

    /**
     * Reactivate a disabled or rejected account.
     */
    public User activateUser(Long userId, String currentAdminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " was not found."));

        user.setStatus(UserStatus.ACTIVE);
        User updated = userRepository.save(user);
        logger.info("Admin '{}' activated user '{}'", currentAdminUsername, user.getUsername());
        return updated;
    }

    /**
     * Toggle active/inactive status for backward compatibility.
     */
    public User toggleUserStatus(Long userId, String currentAdminUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with ID " + userId + " was not found."));

        if (user.getStatus() == UserStatus.ACTIVE) {
            return deactivateUser(userId, currentAdminUsername);
        } else {
            return activateUser(userId, currentAdminUsername);
        }
    }

    @Transactional(readOnly = true)
    public List<User> getPendingUsers() {
        return userRepository.findByStatusOrderByCreatedAtDesc(UserStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public long countUsers() {
        return userRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByRole(Role role) {
        return userRepository.countByRole(role);
    }

    @Transactional(readOnly = true)
    public long countByStatus(UserStatus status) {
        return userRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public long countActiveAdmins() {
        return userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE);
    }
}
