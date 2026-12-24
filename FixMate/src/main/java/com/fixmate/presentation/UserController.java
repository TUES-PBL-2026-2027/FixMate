package com.fixmate.presentation;

import com.fixmate.domain.User;
import com.fixmate.presentation.dto.CreateUserRequest;
import com.fixmate.presentation.dto.UserResponse;
import com.fixmate.service.UserService;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
    }

    @PostMapping("/admins")
    public ResponseEntity<UserResponse> createAdmin(
            @RequestBody CreateUserRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        User createdAdmin = userService.createAdmin(
                request.email(),
                request.username(),
                request.password(),
                requesterId
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .replacePath("/api/users/{id}")
                .buildAndExpand(createdAdmin.getId())
                .toUri();
        return ResponseEntity.created(location).body(UserResponse.from(createdAdmin));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        User user = userService.getUserById(id, requesterId);
        return ResponseEntity.ok(UserResponse.from(user));
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers(
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<UserResponse> users = userService.getAllUsers(requesterId).stream()
                .map(UserResponse::from)
                .toList();
        return ResponseEntity.ok(users);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        userService.deleteUser(id, requesterId);
        return ResponseEntity.noContent().build();
    }
}
