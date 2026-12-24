package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class AdminSeederTest {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;

    @Autowired
    AdminSeederTest(UserService userService, UserRepository userRepository, PasswordHasher passwordHasher) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
    }

    @Test
    void run_missingAdmin_createsAdminAccountOnceAndIsIdempotent() {
        AdminSeeder seeder = new AdminSeeder(userService, "admin@fixmate.local", "admin", "AdminPassword123!");

        seeder.run(new DefaultApplicationArguments());
        seeder.run(new DefaultApplicationArguments());

        assertEquals(1, userRepository.findAll().size());
        User admin = userRepository.findByEmail("admin@fixmate.local").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals("admin", admin.getUsername());
        assertTrue(passwordHasher.matches("AdminPassword123!", admin.getPasswordHash()));
    }

    @Test
    void run_blankAdminConfig_skipsSeedingWithoutError() {
        AdminSeeder seeder = new AdminSeeder(userService, "", "admin", "");

        seeder.run(new DefaultApplicationArguments());

        assertTrue(userRepository.findAll().isEmpty());
    }
}
