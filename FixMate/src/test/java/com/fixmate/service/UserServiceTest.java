package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.DuplicateEmailException;
import com.fixmate.service.exception.InvalidUserInputException;
import com.fixmate.service.exception.UserNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UserServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-03-01T12:30:00Z");

    private final UserRepository userRepository;
    private UserService userService;

    @Autowired
    UserServiceTest(UserRepository userRepository) {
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
    }

    @Test
    void createUser_validInput_savesNormalizedUserWithHashedPasswordAndTimestamp() {
        User created = userService.createUser("  Alice@Example.COM ", "  alice_dev  ", "StrongPass1!");

        assertNotNull(created.getId());
        assertTrue(created.getId() > 0);
        assertEquals("alice@example.com", created.getEmail());
        assertEquals("alice_dev", created.getUsername());
        assertEquals("hashed::StrongPass1!", created.getPasswordHash());
        assertNotEquals("StrongPass1!", created.getPasswordHash());
        assertEquals(FIXED_INSTANT, created.getCreatedAt());
    }

    @Test
    void createUser_duplicateEmailDifferentCase_throwsDuplicateEmailException() {
        userService.createUser("alice@example.com", "alice", "StrongPass1!");

        assertThrows(
                DuplicateEmailException.class,
                () -> userService.createUser("ALICE@example.com", "alice2", "OtherPass1!")
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not-an-email", "missing-domain@", "@missing-local.com", "a@b", "a b@c.com"})
    void createUser_invalidEmail_throwsInvalidUserInputException(String badEmail) {
        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser(badEmail, "validUser", "StrongPass1!")
        );
    }

    @Test
    void createUser_emailExceedingMaxLength_throwsInvalidUserInputException() {
        String longEmail = "a".repeat(UserService.MAX_EMAIL_LENGTH) + "@example.com";

        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser(longEmail, "validUser", "StrongPass1!")
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "ab"})
    void createUser_blankOrTooShortUsername_throwsInvalidUserInputException(String badUsername) {
        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser("alice@example.com", badUsername, "StrongPass1!")
        );
    }

    @Test
    void createUser_usernameExceedingMaxLength_throwsInvalidUserInputException() {
        String longUsername = "u".repeat(UserService.MAX_USERNAME_LENGTH + 1);

        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser("alice@example.com", longUsername, "StrongPass1!")
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"        ", "short1!"})
    void createUser_blankOrTooShortPassword_throwsInvalidUserInputException(String badPassword) {
        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser("alice@example.com", "validUser", badPassword)
        );
    }

    @Test
    void createUser_passwordExceedingBcryptByteLimit_throwsInvalidUserInputException() {
        String tooLongPassword = "p".repeat(UserService.MAX_PASSWORD_BYTES + 1);

        assertThrows(
                InvalidUserInputException.class,
                () -> userService.createUser("alice@example.com", "validUser", tooLongPassword)
        );
    }

    @Test
    void getUserById_existingUser_returnsUser() {
        User created = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        User found = userService.getUserById(created.getId());

        assertEquals(created, found);
    }

    @Test
    void getUserById_nonExistentId_throwsUserNotFoundException() {
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(42L));
    }

    @Test
    void getUserById_nullOrNonPositiveId_throwsInvalidUserInputException() {
        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(null));
        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(0L));
        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(-5L));
    }

    @Test
    void getAllUsers_returnsAllStoredUsersInIdOrder() {
        User first = userService.createUser("one@example.com", "userOne", "StrongPass1!");
        User second = userService.createUser("two@example.com", "userTwo", "StrongPass2!");

        List<User> users = userService.getAllUsers();

        assertEquals(List.of(first, second), users);
    }

    @Test
    void deleteUser_existingUser_removesUserFromRepository() {
        User created = userService.createUser("charlie@example.com", "charlie", "StrongPass1!");

        userService.deleteUser(created.getId());

        assertTrue(userRepository.findById(created.getId()).isEmpty());
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(created.getId()));
    }

    @Test
    void deleteUser_nonExistentId_throwsUserNotFoundException() {
        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(99L));
    }

    @Test
    void deleteUser_nullOrNonPositiveId_throwsInvalidUserInputException() {
        assertThrows(InvalidUserInputException.class, () -> userService.deleteUser(null));
        assertThrows(InvalidUserInputException.class, () -> userService.deleteUser(0L));
        assertThrows(InvalidUserInputException.class, () -> userService.deleteUser(-1L));
    }
}
