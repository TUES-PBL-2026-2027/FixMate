package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.InvalidCredentialsException;
import com.fixmate.service.exception.InvalidTokenException;
import com.fixmate.service.exception.InvalidUserInputException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class AuthServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-03-01T12:30:00Z");
    private static final String TEST_SECRET = "auth-service-test-secret-key-at-least-32-bytes";

    private final UserRepository userRepository;
    private UserService userService;
    private TokenProvider tokenProvider;
    private AuthService authService;

    @Autowired
    AuthServiceTest(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        PasswordHasher fakeHasher = new PasswordHasher() {
            @Override
            public String hash(String rawPassword) {
                return "hashed::" + rawPassword;
            }

            @Override
            public boolean matches(String rawPassword, String passwordHash) {
                return ("hashed::" + rawPassword).equals(passwordHash);
            }
        };
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        userService = new UserService(userRepository, fakeHasher, fixedClock);
        tokenProvider = new JwtTokenProvider(new ObjectMapper(), fixedClock, TEST_SECRET, 3600L);
        authService = new AuthService(userRepository, userService, fakeHasher, tokenProvider);
    }

    @Test
    void register_validInput_createsUserAndReturnsValidToken() {
        AuthResult result = authService.register("ivan@example.com", "ivan", "StrongPass1!");

        assertNotNull(result.user().getId());
        assertEquals("ivan@example.com", result.user().getEmail());
        assertEquals(result.user().getId(), tokenProvider.extractUserId(result.accessToken()));
    }

    @Test
    void login_validCredentialsWithMixedCaseEmail_returnsTokenAndUser() {
        User created = userService.createUser("maria@example.com", "maria", "StrongPass1!");

        AuthResult result = authService.login("  MARIA@Example.COM ", "StrongPass1!");

        assertEquals(created, result.user());
        assertEquals(created.getId(), tokenProvider.extractUserId(result.accessToken()));
    }

    @Test
    void login_wrongPassword_throwsInvalidCredentialsException() {
        userService.createUser("maria@example.com", "maria", "StrongPass1!");

        InvalidCredentialsException ex = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login("maria@example.com", "WrongPass1!")
        );
        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    void login_unknownEmail_throwsSameGenericInvalidCredentialsException() {
        InvalidCredentialsException ex = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login("nobody@example.com", "StrongPass1!")
        );
        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    void login_blankEmailOrPassword_throwsInvalidUserInputException() {
        assertThrows(InvalidUserInputException.class, () -> authService.login("   ", "StrongPass1!"));
        assertThrows(InvalidUserInputException.class, () -> authService.login("maria@example.com", "   "));
    }

    @Test
    void getAuthenticatedUser_existingUser_returnsUser() {
        User created = userService.createUser("georgi@example.com", "georgi", "StrongPass1!");

        assertEquals(created, authService.getAuthenticatedUser(created.getId()));
    }

    @Test
    void getAuthenticatedUser_deletedOrMissingUser_throwsInvalidTokenException() {
        User created = userService.createUser("georgi@example.com", "georgi", "StrongPass1!");
        userService.deleteUser(created.getId(), created.getId());

        assertThrows(InvalidTokenException.class, () -> authService.getAuthenticatedUser(created.getId()));
        assertThrows(InvalidTokenException.class, () -> authService.getAuthenticatedUser(null));
    }
}
