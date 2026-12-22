package com.fixmate.service;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.DuplicateEmailException;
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
        String normalizedEmail = validateAndNormalizeEmail(email);
        String normalizedUsername = validateAndNormalizeUsername(username);
        validatePassword(rawPassword);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        String passwordHash = passwordHasher.hash(rawPassword);
        User newUser = new User(null, normalizedEmail, normalizedUsername, passwordHash, Instant.now(clock));
        return userRepository.save(newUser);
    }

    public User getUserById(Long id) {
        validateUserId(id);
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public void deleteUser(Long id) {
        validateUserId(id);
        boolean deleted = userRepository.deleteById(id);
        if (!deleted) {
            throw new UserNotFoundException(id);
        }
    }

    String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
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
