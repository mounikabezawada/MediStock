package com.medistock.repository;

import com.medistock.model.Role;
import com.medistock.model.User;
import com.medistock.model.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for User entity operations.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByOrderByCreatedAtDesc();

    List<User> findByStatusOrderByCreatedAtDesc(UserStatus status);

    long countByRole(Role role);

    long countByStatus(UserStatus status);

    long countByRoleAndStatus(Role role, UserStatus status);
}
