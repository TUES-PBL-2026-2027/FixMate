package com.fixmate.presentation;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixmate.domain.Device;
import com.fixmate.domain.User;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.DeviceService;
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
class ChatControllerTest {

    private final WebApplicationContext webApplicationContext;
    private final UserService userService;
    private final UserRepository userRepository;
    private final DeviceService deviceService;
    private final TokenProvider tokenProvider;
    private MockMvc mockMvc;

    @Autowired
    ChatControllerTest(
            WebApplicationContext webApplicationContext,
            UserService userService,
            UserRepository userRepository,
            DeviceService deviceService,
            TokenProvider tokenProvider
    ) {
        this.webApplicationContext = webApplicationContext;
        this.userService = userService;
        this.userRepository = userRepository;
        this.deviceService = deviceService;
        this.tokenProvider = tokenProvider;
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void askAssistant_enforcesAuthRoleValidationAndReturnsReply() throws Exception {
        User headAdmin = createHeadAdmin();
        User vesko = userService.createUser("vesko@example.com", "vesko", "StrongPassword1!");
        Device washer = deviceService.createDevice(
                "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: check water hose.", headAdmin.getId()
        );
        var userDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-55", vesko.getId());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Help\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/chat")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Help\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/chat")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/chat")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userDeviceId\": " + userDevice.getId() + ", \"message\": \"What is error 4E?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategy").value("mock"))
                .andExpect(jsonPath("$.reply", containsString("Hi vesko!")))
                .andExpect(jsonPath("$.reply", containsString("Error 4E: check water hose.")));
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
