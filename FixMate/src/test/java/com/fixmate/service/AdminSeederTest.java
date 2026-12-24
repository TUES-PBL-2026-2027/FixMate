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
    void run_missingHeadAdmin_createsHeadAdminAccountOnceAndIsIdempotent() {
        AdminSeeder seeder = new AdminSeeder(userService, "admin@fixmate.local", "head_admin", "AdminPassword123!");

        seeder.run(new DefaultApplicationArguments());
        seeder.run(new DefaultApplicationArguments());

        assertEquals(1, userRepository.findAll().size());
        User headAdmin = userRepository.findByEmail("admin@fixmate.local").orElseThrow();
        assertEquals(Role.HEAD_ADMIN, headAdmin.getRole());
        assertEquals("head_admin", headAdmin.getUsername());
        assertTrue(passwordHasher.matches("AdminPassword123!", headAdmin.getPasswordHash()));
    }

    @Test
    void run_blankAdminConfig_skipsSeedingWithoutError() {
        AdminSeeder seeder = new AdminSeeder(userService, "", "head_admin", "");

        seeder.run(new DefaultApplicationArguments());

        assertTrue(userRepository.findAll().isEmpty());
    }
}
