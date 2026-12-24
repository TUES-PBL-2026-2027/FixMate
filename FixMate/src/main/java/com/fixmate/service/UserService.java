package com.fixmate.service;

import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.DuplicateEmailException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidTokenException;
import com.fixmate.service.exception.InvalidUserInputException;
import com.fixmate.service.exception.UserNotFoundException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    public static final int MAX_EMAIL_LENGTH = 255;
    public static final int MIN_USERNAME_LENGTH = 3;
    public static final int MAX_USERNAME_LENGTH = 50;
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_BYTES = 72;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordHasher passwordHasher, Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public User createUser(String email, String username, String rawPassword) {
        return createUserWithRole(email, username, rawPassword, Role.USER);
    }

    public boolean createHeadAdminIfMissing(String email, String username, String rawPassword) {
        String normalizedEmail = validateAndNormalizeEmail(email);
        if (userRepository.existsByEmail(normalizedEmail)) {
            return false;
        }
        createUserWithRole(email, username, rawPassword, Role.HEAD_ADMIN);
        return true;
    }

    public User getUserById(Long targetUserId, Long requesterId) {
        validateUserId(targetUserId);
        requireSelfOrAdmin(requesterId, targetUserId);
        return userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException(targetUserId));
    }

    public List<User> getAllUsers(Long requesterId) {
        requireAdmin(requesterId);
        return userRepository.findAll();
    }

    public User updateUserRole(Long targetUserId, Role newRole, Long requesterId) {
        validateUserId(targetUserId);
        User requester = requireAdmin(requesterId);
        if (newRole == null) {
            throw new InvalidUserInputException("Role must not be null");
        }
        if (newRole == Role.HEAD_ADMIN) {
            throw new ForbiddenException("HEAD_ADMIN role cannot be assigned");
        }

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException(targetUserId));

        if (targetUser.getRole() == Role.HEAD_ADMIN) {
            throw new ForbiddenException("HEAD_ADMIN role cannot be changed");
        }
        if (targetUser.getRole() == newRole) {
            throw new InvalidUserInputException("User already has role " + newRole);
        }
        if (targetUser.getRole() == Role.ADMIN && requester.getRole() != Role.HEAD_ADMIN) {
            throw new ForbiddenException("Only HEAD_ADMIN can demote an admin");
        }

        return userRepository.save(targetUser.withRole(newRole));
    }

    public void deleteUser(Long targetUserId, Long requesterId) {
        validateUserId(targetUserId);
        User requester = requireSelfOrAdmin(requesterId, targetUserId);

        User targetUser = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UserNotFoundException(targetUserId));

        if (targetUser.getRole() == Role.HEAD_ADMIN) {
            throw new ForbiddenException("HEAD_ADMIN account cannot be deleted");
        }
        if (targetUser.getRole() == Role.ADMIN
                && !requester.getId().equals(targetUser.getId())
                && requester.getRole() != Role.HEAD_ADMIN) {
            throw new ForbiddenException("Only HEAD_ADMIN can delete another admin");
        }

        userRepository.deleteById(targetUserId);
    }

    public User requireAdmin(Long requesterId) {
        User requester = requireRequester(requesterId);
        if (!requester.getRole().isAdminOrHigher()) {
            throw new ForbiddenException("Admin access is required");
        }
        return requester;
    }

    public User requireStandardUser(Long requesterId) {
        User requester = requireRequester(requesterId);
        if (requester.getRole() != Role.USER) {
            throw new ForbiddenException("Only standard users can manage personal devices");
        }
        return requester;
    }

    public User requireAuthenticatedUser(Long requesterId) {
        return requireRequester(requesterId);
    }

    String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private User createUserWithRole(String email, String username, String rawPassword, Role role) {
        String normalizedEmail = validateAndNormalizeEmail(email);
        String normalizedUsername = validateAndNormalizeUsername(username);
        validatePassword(rawPassword);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        String passwordHash = passwordHasher.hash(rawPassword);
        User newUser = new User(null, normalizedEmail, normalizedUsername, passwordHash, role, Instant.now(clock));
        return userRepository.save(newUser);
    }

    private User requireSelfOrAdmin(Long requesterId, Long targetUserId) {
        User requester = requireRequester(requesterId);
        if (!requester.getId().equals(targetUserId) && !requester.getRole().isAdminOrHigher()) {
            throw new ForbiddenException("You do not have permission to access this user");
        }
        return requester;
    }

    private User requireRequester(Long requesterId) {
        if (requesterId == null || requesterId <= 0) {
            throw new InvalidTokenException("Authentication token subject is invalid");
        }
        return userRepository.findById(requesterId)
                .orElseThrow(() -> new InvalidTokenException("Authenticated user no longer exists"));
    }

    private String validateAndNormalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidUserInputException("Email must not be blank");
        }
        String normalized = normalizeEmail(email);
        if (normalized.length() > MAX_EMAIL_LENGTH) {
            throw new InvalidUserInputException("Email must be at most " + MAX_EMAIL_LENGTH + " characters");
        }
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new InvalidUserInputException("Email format is invalid");
        }
        return normalized;
    }

    private String validateAndNormalizeUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new InvalidUserInputException("Username must not be blank");
        }
        String normalized = username.trim();
        if (normalized.length() < MIN_USERNAME_LENGTH || normalized.length() > MAX_USERNAME_LENGTH) {
            throw new InvalidUserInputException(
                    "Username must be between " + MIN_USERNAME_LENGTH + " and " + MAX_USERNAME_LENGTH + " characters");
        }
        return normalized;
    }

    private void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new InvalidUserInputException("Password must not be blank");
        }
        if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidUserInputException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        // BCrypt silently truncates passwords longer than 72 UTF-8 bytes.
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new InvalidUserInputException("Password must be at most " + MAX_PASSWORD_BYTES + " bytes");
        }
    }

    private void validateUserId(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidUserInputException("User id must be a positive number");
        }
    }
}
