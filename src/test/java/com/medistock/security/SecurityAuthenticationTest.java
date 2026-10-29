package com.medistock.security;

import com.medistock.model.Medicine;
import com.medistock.model.Role;
import com.medistock.model.User;
import com.medistock.model.UserStatus;
import com.medistock.repository.MedicineRepository;
import com.medistock.repository.UserRepository;
import com.medistock.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAuthenticationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MedicineRepository medicineRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long sampleMedicineId;
    private Long adminUserId;
    private Long activePharmacistId;

    @BeforeEach
    void setUp() {
        // Ensure standard initial users exist with ACTIVE status
        User admin = userService.registerInitialUser("admin", "Admin@123", "System Admin", "admin@medistock.com", Role.ADMIN, UserStatus.ACTIVE);
        adminUserId = admin.getId();

        User pharmacist = userService.registerInitialUser("pharmacist", "Pharm@123", "Sarah Jenkins", "pharmacist@medistock.com", Role.PHARMACIST, UserStatus.ACTIVE);
        activePharmacistId = pharmacist.getId();

        // Ensure sample medicine exists for action testing
        if (medicineRepository.count() == 0) {
            Medicine med = medicineRepository.save(new Medicine("Test Paracetamol", "BAT-TEST", 20,
                    new BigDecimal("5.00"), LocalDate.now().plusMonths(6), 10));
            sampleMedicineId = med.getId();
        } else {
            sampleMedicineId = medicineRepository.findAll().get(0).getId();
        }
    }

    // ==========================================
    // 1. LOGIN & REGISTRATION PAGE ACCESS TESTS
    // ==========================================

    @Test
    @DisplayName("Unauthenticated user can load login page successfully")
    void testLoginPageLoadsSuccessfully() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("MediStock")))
                .andExpect(content().string(containsString("Sign In to MediStock")))
                .andExpect(content().string(containsString("Create Pharmacist Account")));
    }

    @Test
    @DisplayName("Unauthenticated user can load registration page successfully")
    void testRegistrationPageLoadsSuccessfully() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(content().string(containsString("Pharmacist Account Registration")))
                .andExpect(content().string(containsString("Pending Approval")));
    }

    @Test
    @DisplayName("Login page displays error alert when ?error parameter is present")
    void testLoginPageDisplaysErrorOnParam() throws Exception {
        mockMvc.perform(get("/login?error=true"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Access Denied")));
    }

    @Test
    @DisplayName("Login page displays logout alert when ?logout parameter is present")
    void testLoginPageDisplaysLogoutOnParam() throws Exception {
        mockMvc.perform(get("/login?logout=true"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Signed Out")));
    }

    @Test
    @DisplayName("Login page displays registration received notice when ?registered is present")
    void testLoginPageDisplaysRegisteredNotice() throws Exception {
        mockMvc.perform(get("/login?registered=true"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("pending administrator review")));
    }

    // ==========================================
    // 2. PHARMACIST REGISTRATION & SECURITY TESTS
    // ==========================================

    @Test
    @DisplayName("Successful public pharmacist registration creates account with PENDING status and BCrypt hashed password")
    void testSuccessfulPharmacistRegistration() throws Exception {
        String testUser = "pharm_reg_" + System.currentTimeMillis();
        String testEmail = testUser + "@pharmacy.com";

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Dr. Alex Pharmacist")
                        .param("username", testUser)
                        .param("email", testEmail)
                        .param("password", "SafePassword123!")
                        .param("confirmPassword", "SafePassword123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered=true"))
                .andExpect(flash().attributeExists("registeredSuccess"));

        // Verify entity in repository
        User saved = userRepository.findByUsernameIgnoreCase(testUser).orElse(null);
        assertNotNull(saved, "Pharmacist should be saved in database");
        assertEquals(Role.PHARMACIST, saved.getRole(), "Role must be strictly PHARMACIST");
        assertEquals(UserStatus.PENDING, saved.getStatus(), "Initial status must strictly be PENDING");
        assertFalse(saved.isActive(), "Pending account must not be active");

        // Verify BCrypt password hashing
        assertTrue(saved.getPassword().startsWith("$2a$"), "Password must be BCrypt hashed");
        assertTrue(passwordEncoder.matches("SafePassword123!", saved.getPassword()), "BCrypt hash must match raw password");
    }

    @Test
    @DisplayName("Public registration cannot privilege escalate to ADMIN or ACTIVE status via request parameters")
    void testPublicRegistrationCannotPrivilegeEscalate() throws Exception {
        String testUser = "hacker_" + System.currentTimeMillis();

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Malicious User")
                        .param("username", testUser)
                        .param("email", testUser + "@test.com")
                        .param("password", "HackedPass123!")
                        .param("confirmPassword", "HackedPass123!")
                        .param("role", "ADMIN")           // Attempt mass assignment
                        .param("status", "ACTIVE"))       // Attempt mass assignment
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered=true"));

        User saved = userRepository.findByUsernameIgnoreCase(testUser).orElseThrow();
        assertEquals(Role.PHARMACIST, saved.getRole(), "Server must enforce PHARMACIST role");
        assertEquals(UserStatus.PENDING, saved.getStatus(), "Server must enforce PENDING status");
    }

    @Test
    @DisplayName("Registration rejects duplicate username")
    void testRegistrationRejectsDuplicateUsername() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Duplicate Admin")
                        .param("username", "admin") // Existing username
                        .param("email", "newadmin@pharmacy.com")
                        .param("password", "SecurePass123!")
                        .param("confirmPassword", "SecurePass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "username"));
    }

    @Test
    @DisplayName("Registration rejects duplicate email address")
    void testRegistrationRejectsDuplicateEmail() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Duplicate Email")
                        .param("username", "uniqueuser123")
                        .param("email", "admin@medistock.com") // Existing email
                        .param("password", "SecurePass123!")
                        .param("confirmPassword", "SecurePass123!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "email"));
    }

    @Test
    @DisplayName("Registration rejects mismatched confirm password")
    void testRegistrationRejectsPasswordMismatch() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Mismatch Tester")
                        .param("username", "mismatchuser")
                        .param("email", "mismatch@test.com")
                        .param("password", "SecurePassword1!")
                        .param("confirmPassword", "DifferentPassword2@"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "confirmPassword"));
    }

    @Test
    @DisplayName("Registration rejects short password (< 8 chars)")
    void testRegistrationRejectsShortPassword() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Short Pass")
                        .param("username", "shortpass")
                        .param("email", "short@test.com")
                        .param("password", "short")
                        .param("confirmPassword", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registrationDto", "password"));
    }

    // ==========================================
    // 3. AUTHENTICATION & ACCESS CONTROL TESTS
    // ==========================================

    @Test
    @DisplayName("Admin user can authenticate successfully and redirect to dashboard")
    void testAdminSuccessfulLogin() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));
    }

    @Test
    @DisplayName("Approved active pharmacist can authenticate successfully")
    void testPharmacistSuccessfulLogin() throws Exception {
        mockMvc.perform(formLogin("/login").user("pharmacist").password("Pharm@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"))
                .andExpect(authenticated().withUsername("pharmacist").withRoles("PHARMACIST"));
    }

    @Test
    @DisplayName("Approved active pharmacist can also authenticate with Pharma@123")
    void testPharmacistLoginWithPharmaTypo() throws Exception {
        mockMvc.perform(formLogin("/login").user("pharmacist").password("Pharma@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/medicines"))
                .andExpect(authenticated().withUsername("pharmacist").withRoles("PHARMACIST"));
    }

    @Test
    @DisplayName("Pending pharmacist account CANNOT authenticate and is rejected")
    void testPendingAccountCannotLogin() throws Exception {
        String testUser = "pending_" + System.currentTimeMillis();
        userService.registerInitialUser(testUser, "PendingPass123!", "Pending Tester", testUser + "@test.com", Role.PHARMACIST, UserStatus.PENDING);

        mockMvc.perform(formLogin("/login").user(testUser).password("PendingPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Disabled pharmacist account CANNOT authenticate and is rejected")
    void testDisabledAccountCannotLogin() throws Exception {
        String testUser = "disabled_" + System.currentTimeMillis();
        userService.registerInitialUser(testUser, "DisabledPass123!", "Disabled Tester", testUser + "@test.com", Role.PHARMACIST, UserStatus.DISABLED);

        mockMvc.perform(formLogin("/login").user(testUser).password("DisabledPass123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Login with invalid password fails and redirects with error")
    void testInvalidPasswordFails() throws Exception {
        mockMvc.perform(formLogin("/login").user("admin").password("WrongPassword99!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Unauthenticated request to protected dashboard redirects to login page")
    void testUnauthenticatedAccessRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/medicines"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Unauthenticated request to user management redirects to login page")
    void testUnauthenticatedUserManagementRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    // ==========================================
    // 4. ROLE-BASED ACCESS CONTROL (RBAC) TESTS
    // ==========================================

    @Test
    @DisplayName("Pharmacist is forbidden (403) from accessing User Management")
    @WithMockUser(username = "pharmacist", roles = "PHARMACIST")
    void testPharmacistForbiddenFromUserManagement() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Pharmacist is forbidden (403) from deleting medicines")
    @WithMockUser(username = "pharmacist", roles = "PHARMACIST")
    void testPharmacistForbiddenFromDeletingMedicine() throws Exception {
        mockMvc.perform(post("/medicines/" + sampleMedicineId + "/delete").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Pharmacist is forbidden (403) from adding new medicines")
    @WithMockUser(username = "pharmacist", roles = "PHARMACIST")
    void testPharmacistForbiddenFromAddingMedicine() throws Exception {
        mockMvc.perform(get("/medicines/new"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Pharmacist can access medicine dashboard and view inventory records")
    @WithMockUser(username = "pharmacist", roles = "PHARMACIST")
    void testPharmacistCanAccessDashboard() throws Exception {
        mockMvc.perform(get("/medicines"))
                .andExpect(status().isOk())
                .andExpect(view().name("medicines/dashboard"));
    }

    @Test
    @DisplayName("Pharmacist can access medicine edit form to manage stock levels")
    @WithMockUser(username = "pharmacist", roles = "PHARMACIST")
    void testPharmacistCanAccessEditForm() throws Exception {
        mockMvc.perform(get("/medicines/" + sampleMedicineId + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("medicines/form"));
    }

    // ==========================================
    // 5. ADMINISTRATOR ACCOUNT MANAGEMENT TESTS
    // ==========================================

    @Test
    @DisplayName("Administrator can view User Management page with pending queue")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testAdminCanAccessUserManagement() throws Exception {
        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("users/index"))
                .andExpect(model().attributeExists("users"))
                .andExpect(model().attributeExists("pendingUsers"))
                .andExpect(model().attributeExists("userForm"));
    }

    @Test
    @DisplayName("Administrator can approve a pending pharmacist registration")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testAdminCanApprovePendingUser() throws Exception {
        String testUser = "pending_approve_" + System.currentTimeMillis();
        User pending = userService.registerInitialUser(testUser, "PendingPass123!", "Approval Target", testUser + "@test.com", Role.PHARMACIST, UserStatus.PENDING);
        assertEquals(UserStatus.PENDING, pending.getStatus());

        mockMvc.perform(post("/users/" + pending.getId() + "/approve").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("successMessage"));

        User approved = userRepository.findById(pending.getId()).orElseThrow();
        assertEquals(UserStatus.ACTIVE, approved.getStatus(), "Status must become ACTIVE after approval");
        assertTrue(approved.isActive());
    }

    @Test
    @DisplayName("Administrator can reject a pending pharmacist registration")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testAdminCanRejectPendingUser() throws Exception {
        String testUser = "pending_reject_" + System.currentTimeMillis();
        User pending = userService.registerInitialUser(testUser, "PendingPass123!", "Rejection Target", testUser + "@test.com", Role.PHARMACIST, UserStatus.PENDING);

        mockMvc.perform(post("/users/" + pending.getId() + "/reject").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("successMessage"));

        User rejected = userRepository.findById(pending.getId()).orElseThrow();
        assertEquals(UserStatus.REJECTED, rejected.getStatus(), "Status must become REJECTED");
    }

    @Test
    @DisplayName("Administrator is prevented from deactivating their own account")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testAdminCannotDeactivateSelf() throws Exception {
        mockMvc.perform(post("/users/" + adminUserId + "/deactivate").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("errorMessage"));

        User admin = userRepository.findById(adminUserId).orElseThrow();
        assertEquals(UserStatus.ACTIVE, admin.getStatus(), "Admin account must remain active");
    }

    @Test
    @DisplayName("Administrator can deactivate and reactivate pharmacist accounts")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testAdminCanDeactivateAndReactivatePharmacist() throws Exception {
        // Deactivate
        mockMvc.perform(post("/users/" + activePharmacistId + "/deactivate").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("successMessage"));

        User deactivated = userRepository.findById(activePharmacistId).orElseThrow();
        assertEquals(UserStatus.DISABLED, deactivated.getStatus());

        // Reactivate
        mockMvc.perform(post("/users/" + activePharmacistId + "/activate").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/users"))
                .andExpect(flash().attributeExists("successMessage"));

        User reactivated = userRepository.findById(activePharmacistId).orElseThrow();
        assertEquals(UserStatus.ACTIVE, reactivated.getStatus());
    }

    @Test
    @DisplayName("Logout successfully terminates session and redirects to login")
    @WithMockUser(username = "admin", roles = "ADMIN")
    void testLogout() throws Exception {
        mockMvc.perform(logout("/logout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"))
                .andExpect(unauthenticated());
    }
}
