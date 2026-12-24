package com.fixmate.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.TokenProvider;
import com.fixmate.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
class UserControllerTest {

    private final WebApplicationContext webApplicationContext;
    private final UserService userService;
    private final UserRepository userRepository;
    private final TokenProvider tokenProvider;
    private MockMvc mockMvc;

    @Autowired
    UserControllerTest(
            WebApplicationContext webApplicationContext,
            UserService userService,
            UserRepository userRepository,
            TokenProvider tokenProvider
    ) {
        this.webApplicationContext = webApplicationContext;
        this.userService = userService;
        this.userRepository = userRepository;
        this.tokenProvider = tokenProvider;
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void getAllUsers_unauthenticatedReturns401_regularUserReturns403_adminReturns200() throws Exception {
        User admin = createAdmin();
        User regularUser = userService.createUser("ivan@example.com", "ivan", "StrongPassword1!");

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("ADMIN"))
                .andExpect(jsonPath("$[1].role").value("USER"));
    }

    @Test
    void getUserById_selfAndAdminReturn200_otherRegularUserReturns403() throws Exception {
        User admin = createAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPassword1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPassword1!");

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(bob)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"));

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(alice)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateUserRole_adminPromotesUserAndNewAdminCanListUsers_regularUserGets403() throws Exception {
        User admin = createAdmin();
        User bob = userService.createUser("bob@example.com", "bob", "StrongPassword1!");

        mockMvc.perform(patch("/api/users/" + bob.getId() + "/role")
                        .header(HttpHeaders.AUTHORIZATION, bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"ADMIN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/users/" + bob.getId() + "/role")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(bob.getId()))
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(bob)))
                .andExpect(status().isOk());
    }

    @Test
    void deleteUser_selfAndAdminReturn204_otherRegularUserReturns403() throws Exception {
        User admin = createAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPassword1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPassword1!");

        mockMvc.perform(delete("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(alice)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/users/" + alice.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(alice)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNotFound());
    }

    @Test
    void postUsers_endpointRemoved_returns405MethodNotAllowed() throws Exception {
        User admin = createAdmin();

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "new@example.com",
                                  "username": "newuser",
                                  "password": "StrongPassword1!"
                                }
                                """))
                .andExpect(status().isMethodNotAllowed());
    }

    private User createAdmin() {
        userService.createAdminIfMissing("admin@fixmate.local", "admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
