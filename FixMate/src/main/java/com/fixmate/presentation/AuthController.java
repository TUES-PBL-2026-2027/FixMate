package com.fixmate.presentation;

import com.fixmate.domain.User;
import com.fixmate.presentation.dto.AuthResponse;
import com.fixmate.presentation.dto.CreateUserRequest;
import com.fixmate.presentation.dto.LoginRequest;
import com.fixmate.presentation.dto.UserResponse;
import com.fixmate.service.AuthResult;
import com.fixmate.service.AuthService;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService must not be null");
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody CreateUserRequest request) {
        AuthResult result = authService.register(
                request.email(),
                request.username(),
                request.password()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(AuthResponse.from(result));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        AuthResult result = authService.login(request.email(), request.password());
        return ResponseEntity.ok(AuthResponse.from(result));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long userId
    ) {
        User currentUser = authService.getAuthenticatedUser(userId);
        return ResponseEntity.ok(UserResponse.from(currentUser));
    }
}
