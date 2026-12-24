package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.DuplicateEmailException;
import com.fixmate.service.exception.ForbiddenException;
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
    void createUser_validInput_savesNormalizedUserWithDefaultUserRoleAndTimestamp() {
        User created = userService.createUser("  Alice@Example.COM ", "  alice_dev  ", "StrongPass1!");

        assertNotNull(created.getId());
        assertTrue(created.getId() > 0);
        assertEquals("alice@example.com", created.getEmail());
        assertEquals("alice_dev", created.getUsername());
        assertEquals(Role.USER, created.getRole());
        assertEquals("hashed::StrongPass1!", created.getPasswordHash());
        assertNotEquals("StrongPass1!", created.getPasswordHash());
        assertEquals(FIXED_INSTANT, created.getCreatedAt());
    }

    @Test
    void createHeadAdminIfMissing_createsHeadAdminOnceAndSkipsIfAlreadyExists() {
        assertTrue(userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!"));
        assertFalse(userService.createHeadAdminIfMissing("ADMIN@fixmate.local", "head_admin", "AdminPass1!"));

        User headAdmin = userRepository.findByEmail("admin@fixmate.local").orElseThrow();
        assertEquals(Role.HEAD_ADMIN, headAdmin.getRole());
        assertEquals("head_admin", headAdmin.getUsername());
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
    void getUserById_selfAdminOrHeadAdmin_returnsUser() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertEquals(bob, userService.getUserById(bob.getId(), bob.getId()));
        assertEquals(bob, userService.getUserById(bob.getId(), admin.getId()));
        assertEquals(bob, userService.getUserById(bob.getId(), headAdmin.getId()));
    }

    @Test
    void getUserById_regularUserAccessingAnotherUser_throwsForbiddenException() {
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertThrows(ForbiddenException.class, () -> userService.getUserById(bob.getId(), alice.getId()));
    }

    @Test
    void getUserById_adminRequestingNonExistentId_throwsUserNotFoundException() {
        User headAdmin = createSeededHeadAdmin();

        assertThrows(UserNotFoundException.class, () -> userService.getUserById(99999L, headAdmin.getId()));
    }

    @Test
    void getUserById_nullOrNonPositiveId_throwsInvalidUserInputException() {
        User headAdmin = createSeededHeadAdmin();

        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(null, headAdmin.getId()));
        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(0L, headAdmin.getId()));
        assertThrows(InvalidUserInputException.class, () -> userService.getUserById(-5L, headAdmin.getId()));
    }

    @Test
    void getAllUsers_asAdminOrHeadAdmin_returnsAllUsersInIdOrder() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "one@example.com", "userOne");
        User regular = userService.createUser("two@example.com", "userTwo", "StrongPass2!");

        assertEquals(List.of(headAdmin, admin, regular), userService.getAllUsers(headAdmin.getId()));
        assertEquals(List.of(headAdmin, admin, regular), userService.getAllUsers(admin.getId()));
    }

    @Test
    void getAllUsers_asRegularUser_throwsForbiddenException() {
        User regularUser = userService.createUser("one@example.com", "userOne", "StrongPass1!");

        assertThrows(ForbiddenException.class, () -> userService.getAllUsers(regularUser.getId()));
    }

    @Test
    void updateUserRole_adminAndHeadAdminCanPromoteUser() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        User promoted = userService.updateUserRole(bob.getId(), Role.ADMIN, admin.getId());

        assertEquals(Role.ADMIN, promoted.getRole());
        assertEquals(Role.ADMIN, userRepository.findById(bob.getId()).orElseThrow().getRole());
    }

    @Test
    void updateUserRole_headAdminDemotesAdmin_succeeds() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");

        User demoted = userService.updateUserRole(admin.getId(), Role.USER, headAdmin.getId());

        assertEquals(Role.USER, demoted.getRole());
    }

    @Test
    void updateUserRole_regularAdminCannotDemoteAnyAdmin() {
        User headAdmin = createSeededHeadAdmin();
        User admin1 = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User admin2 = createPromotedAdmin(headAdmin, "admin2@example.com", "admin2");

        assertThrows(
                ForbiddenException.class,
                () -> userService.updateUserRole(admin2.getId(), Role.USER, admin1.getId())
        );
        assertThrows(
                ForbiddenException.class,
                () -> userService.updateUserRole(admin1.getId(), Role.USER, admin1.getId())
        );
        assertThrows(
                ForbiddenException.class,
                () -> userService.updateUserRole(headAdmin.getId(), Role.USER, admin1.getId())
        );
    }

    @Test
    void updateUserRole_headAdminCannotBeDemotedOrAssigned() {
        User headAdmin = createSeededHeadAdmin();
        User user = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertThrows(
                ForbiddenException.class,
                () -> userService.updateUserRole(headAdmin.getId(), Role.USER, headAdmin.getId())
        );
        assertThrows(
                ForbiddenException.class,
                () -> userService.updateUserRole(user.getId(), Role.HEAD_ADMIN, headAdmin.getId())
        );
    }

    @Test
    void updateUserRole_regularUser_throwsForbiddenException() {
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertThrows(ForbiddenException.class, () -> userService.updateUserRole(bob.getId(), Role.ADMIN, alice.getId()));
    }

    @Test
    void updateUserRole_nullRoleOrMissingUser_throwsExpectedException() {
        User headAdmin = createSeededHeadAdmin();
        User user = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertThrows(
                InvalidUserInputException.class,
                () -> userService.updateUserRole(user.getId(), null, headAdmin.getId())
        );
        assertThrows(
                UserNotFoundException.class,
                () -> userService.updateUserRole(99999L, Role.ADMIN, headAdmin.getId())
        );
    }

    @Test
    void updateUserRole_sameRoleAsCurrent_throwsInvalidUserInputException() {
        User headAdmin = createSeededHeadAdmin();
        User user = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        InvalidUserInputException ex = assertThrows(
                InvalidUserInputException.class,
                () -> userService.updateUserRole(user.getId(), Role.USER, headAdmin.getId())
        );
        assertEquals("User already has role USER", ex.getMessage());
    }

    @Test
    void deleteUser_selfAdminAndHeadAdminRulesWorkCorrectly() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User charlie = userService.createUser("charlie@example.com", "charlie", "StrongPass1!");
        User diana = userService.createUser("diana@example.com", "diana", "StrongPass1!");

        userService.deleteUser(charlie.getId(), charlie.getId());
        userService.deleteUser(diana.getId(), admin.getId());
        userService.deleteUser(admin.getId(), headAdmin.getId());

        assertTrue(userRepository.findById(charlie.getId()).isEmpty());
        assertTrue(userRepository.findById(diana.getId()).isEmpty());
        assertTrue(userRepository.findById(admin.getId()).isEmpty());
    }

    @Test
    void deleteUser_headAdminCannotBeDeletedByAnyone() {
        User headAdmin = createSeededHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");

        assertThrows(ForbiddenException.class, () -> userService.deleteUser(headAdmin.getId(), headAdmin.getId()));
        assertThrows(ForbiddenException.class, () -> userService.deleteUser(headAdmin.getId(), admin.getId()));
        assertTrue(userRepository.findById(headAdmin.getId()).isPresent());
    }

    @Test
    void deleteUser_regularAdminCannotDeleteAnotherAdmin() {
        User headAdmin = createSeededHeadAdmin();
        User admin1 = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User admin2 = createPromotedAdmin(headAdmin, "admin2@example.com", "admin2");

        assertThrows(ForbiddenException.class, () -> userService.deleteUser(admin2.getId(), admin1.getId()));
    }

    @Test
    void deleteUser_regularUserDeletingAnotherUser_throwsForbiddenException() {
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");

        assertThrows(ForbiddenException.class, () -> userService.deleteUser(bob.getId(), alice.getId()));
    }

    @Test
    void deleteUser_headAdminDeletingNonExistentId_throwsUserNotFoundException() {
        User headAdmin = createSeededHeadAdmin();

        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(99999L, headAdmin.getId()));
    }

    private User createSeededHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private User createPromotedAdmin(User headAdmin, String email, String username) {
        User created = userService.createUser(email, username, "StrongPass1!");
        return userService.updateUserRole(created.getId(), Role.ADMIN, headAdmin.getId());
    }
}
