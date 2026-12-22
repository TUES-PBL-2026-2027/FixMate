package com.fixmate.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.PasswordHasher;
import com.fixmate.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UserControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-03-01T12:30:00Z");

    private final UserRepository userRepository;
    private UserService userService;
    private MockMvc mockMvc;

    @Autowired
    UserControllerTest(UserRepository userRepository) {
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

        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler(fixedClock))
                .build();
    }

    @Test
    void createUser_validRequest_returns201WithoutPasswordHash() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "ivan@example.com",
                                  "username": "ivan",
                                  "password": "StrongPassword1!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("ivan@example.com"))
                .andExpect(jsonPath("$.username").value("ivan"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void createUser_duplicateEmail_returns409Conflict() throws Exception {
        String body = """
                {
                  "email": "ivan@example.com",
                  "username": "ivan",
                  "password": "StrongPassword1!"
                }
                """;

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createUser_invalidPayload_returns400BadRequest() throws Exception {
        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bad-email",
                                  "username": "iv",
                                  "password": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getUserById_existingAndMissingUser_returns200And404() throws Exception {
        User created = userService.createUser("maria@example.com", "maria", "StrongPassword1!");

        mockMvc.perform(get("/api/users/" + created.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("maria@example.com"));

        mockMvc.perform(get("/api/users/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteUser_existingUser_returns204AndSubsequentGetReturns404() throws Exception {
        User created = userService.createUser("georgi@example.com", "georgi", "StrongPassword1!");

        mockMvc.perform(delete("/api/users/" + created.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/" + created.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUser_nonExistentUser_returns404() throws Exception {
        mockMvc.perform(delete("/api/users/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
