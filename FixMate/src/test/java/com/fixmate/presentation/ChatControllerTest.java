package com.fixmate.presentation;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class ChatControllerTest {

    private final WebApplicationContext webApplicationContext;
    private final UserService userService;
    private final UserRepository userRepository;
    private final DeviceService deviceService;
    private final TokenProvider tokenProvider;
    private final ObjectMapper objectMapper;
    private MockMvc mockMvc;

    @Autowired
    ChatControllerTest(
            WebApplicationContext webApplicationContext,
            UserService userService,
            UserRepository userRepository,
            DeviceService deviceService,
            TokenProvider tokenProvider,
            ObjectMapper objectMapper
    ) {
        this.webApplicationContext = webApplicationContext;
        this.userService = userService;
        this.userRepository = userRepository;
        this.deviceService = deviceService;
        this.tokenProvider = tokenProvider;
        this.objectMapper = objectMapper;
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

    @Test
    void chatSessions_fullCrudAndMessageHistoryFlow() throws Exception {
        User headAdmin = createHeadAdmin();
        User vesko = userService.createUser("vesko@example.com", "vesko", "StrongPassword1!");
        User otherUser = userService.createUser("other@example.com", "other", "StrongPassword1!");
        Device washer = deviceService.createDevice(
                "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: check water hose.", headAdmin.getId()
        );
        var userDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-55", vesko.getId());

        MvcResult createdResult = mockMvc.perform(post("/api/chat/sessions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userDeviceId\": " + userDevice.getId() + ", \"title\": \"Washer Issue\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title").value("Washer Issue"))
                .andExpect(jsonPath("$.userDeviceId").value(userDevice.getId()))
                .andReturn();

        long sessionId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/chat/sessions")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/chat/sessions")
                        .param("userDeviceId", String.valueOf(userDevice.getId()))
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(sessionId))
                .andExpect(jsonPath("$[0].userDeviceId").value(userDevice.getId()));

        mockMvc.perform(get("/api/chat/sessions/" + sessionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherUser)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/chat/sessions/" + sessionId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"What is error 4E?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.userMessage.sender").value("USER"))
                .andExpect(jsonPath("$.aiMessage.sender").value("AI"))
                .andExpect(jsonPath("$.aiMessage.content", containsString("Error 4E: check water hose.")));

        mockMvc.perform(get("/api/chat/sessions/" + sessionId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].sender").value("USER"))
                .andExpect(jsonPath("$[1].sender").value("AI"));

        mockMvc.perform(delete("/api/chat/sessions/" + sessionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/chat/sessions/" + sessionId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isNotFound());
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
