package com.fixmate.service;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.InvalidCredentialsException;
import com.fixmate.service.exception.InvalidTokenException;
import com.fixmate.service.exception.InvalidUserInputException;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final PasswordHasher passwordHasher;
    private final TokenProvider tokenProvider;

    public AuthService(
            UserRepository userRepository,
            UserService userService,
            PasswordHasher passwordHasher,
            TokenProvider tokenProvider
    ) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
        this.passwordHasher = Objects.requireNonNull(passwordHasher, "passwordHasher must not be null");
        this.tokenProvider = Objects.requireNonNull(tokenProvider, "tokenProvider must not be null");
    }

    public AuthResult register(String email, String username, String rawPassword) {
        User createdUser = userService.createUser(email, username, rawPassword);
        return issueAuthResult(createdUser);
    }

    public AuthResult login(String email, String rawPassword) {
        if (email == null || email.isBlank()) {
            throw new InvalidUserInputException("Email must not be blank");
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new InvalidUserInputException("Password must not be blank");
        }

        String normalizedEmail = userService.normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return issueAuthResult(user);
    }

    public User getAuthenticatedUser(Long userId) {
        if (userId == null || userId <= 0) {
            throw new InvalidTokenException("Authentication token subject is invalid");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new InvalidTokenException("Authenticated user no longer exists"));
    }

    private AuthResult issueAuthResult(User user) {
        IssuedToken issuedToken = tokenProvider.generateToken(user);
        return new AuthResult(issuedToken.token(), issuedToken.expiresAt(), user);
    }
}
