package com.fixmate.service;

import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fixmate.admin.seed.enabled", havingValue = "true", matchIfMissing = true)
public class AdminSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserService userService;
    private final String adminEmail;
    private final String adminUsername;
    private final String adminPassword;

    public AdminSeeder(
            UserService userService,
            @Value("${fixmate.admin.email:}") String adminEmail,
            @Value("${fixmate.admin.username:head_admin}") String adminUsername,
            @Value("${fixmate.admin.password:}") String adminPassword
    ) {
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
        this.adminEmail = adminEmail;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            LOGGER.warn("Initial head admin seed skipped because ADMIN_EMAIL or ADMIN_PASSWORD is not configured");
            return;
        }
        boolean created = userService.createHeadAdminIfMissing(adminEmail, adminUsername, adminPassword);
        if (created) {
            LOGGER.info("Seeded initial HEAD_ADMIN account for {}", adminEmail);
        }
    }
}
