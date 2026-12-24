package com.fixmate.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
    void createAdmin_onlyHeadAdminCanCreateAdmins() throws Exception {
        User headAdmin = createHeadAdmin();
        User existingAdmin = userService.createAdmin("admin1@fixmate.local", "admin1", "StrongPass1!", headAdmin.getId());
        User regularUser = userService.createUser("ivan@example.com", "ivan", "StrongPassword1!");

        String body = """
                {
                  "email": "admin2@fixmate.local",
                  "username": "admin2",
                  "password": "StrongPassword1!"
                }
                """;

        mockMvc.perform(post("/api/users/admins")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/users/admins")
                        .header(HttpHeaders.AUTHORIZATION, bearer(existingAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/users/admins")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("admin2@fixmate.local"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void getAllUsers_unauthenticatedReturns401_regularUserReturns403_headAdminReturns200() throws Exception {
        User headAdmin = createHeadAdmin();
        User regularUser = userService.createUser("ivan@example.com", "ivan", "StrongPassword1!");

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].role").value("HEAD_ADMIN"))
                .andExpect(jsonPath("$[1].role").value("USER"));
    }

    @Test
    void getUserById_selfAndHeadAdminReturn200_otherRegularUserReturns403() throws Exception {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPassword1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPassword1!");

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(bob)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"));

        mockMvc.perform(get("/api/users/" + bob.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(alice)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteUser_headAdminProtected_onlyHeadAdminCanDeleteOtherAdmins() throws Exception {
        User headAdmin = createHeadAdmin();
        User admin1 = userService.createAdmin("admin1@example.com", "admin1", "StrongPass1!", headAdmin.getId());
        User admin2 = userService.createAdmin("admin2@example.com", "admin2", "StrongPass1!", headAdmin.getId());
        User regularUser = userService.createUser("georgi@example.com", "georgi", "StrongPassword1!");

        mockMvc.perform(delete("/api/users/" + headAdmin.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/users/" + admin2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin1)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/users/" + regularUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin1)))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/users/" + admin2.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isNoContent());
    }

    @Test
    void postUsers_endpointRemoved_returns405MethodNotAllowed() throws Exception {
        User headAdmin = createHeadAdmin();

        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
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

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
