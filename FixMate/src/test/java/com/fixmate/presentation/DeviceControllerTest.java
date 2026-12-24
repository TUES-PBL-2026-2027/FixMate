package com.fixmate.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fixmate.domain.Device;
import com.fixmate.domain.Role;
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
class DeviceControllerTest {

    private final WebApplicationContext webApplicationContext;
    private final UserService userService;
    private final UserRepository userRepository;
    private final DeviceService deviceService;
    private final TokenProvider tokenProvider;
    private final ObjectMapper objectMapper;
    private MockMvc mockMvc;

    @Autowired
    DeviceControllerTest(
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
    void catalogEndpoints_enforceAuthenticationAndAdminPermissions() throws Exception {
        User headAdmin = createHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User regularUser = userService.createUser("vesko@example.com", "vesko", "StrongPassword1!");

        mockMvc.perform(get("/api/devices"))
                .andExpect(status().isUnauthorized());

        String createPayload = """
                {
                  "name": "EcoBubble Washer",
                  "category": "Washing Machine",
                  "brand": "Samsung",
                  "model": "WW90T534",
                  "manualText": "Code 4E means water supply issue."
                }
                """;

        mockMvc.perform(post("/api/devices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        MvcResult createdResult = mockMvc.perform(post("/api/devices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("EcoBubble Washer"))
                .andExpect(jsonPath("$.brand").value("Samsung"))
                .andReturn();

        long deviceId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/devices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].model").value("WW90T534"));

        mockMvc.perform(put("/api/devices/" + deviceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "EcoBubble Washer Pro",
                                  "category": "Washing Machine",
                                  "brand": "Samsung",
                                  "model": "WW90T534",
                                  "manualText": "Updated manual."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("EcoBubble Washer Pro"));

        mockMvc.perform(delete("/api/devices/" + deviceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isNoContent());
    }

    @Test
    void myDevicesEndpoints_onlyStandardUsersCanPickDevices_adminsGet403() throws Exception {
        User headAdmin = createHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User regularUser = userService.createUser("vesko@example.com", "vesko", "StrongPassword1!");
        Device washer = deviceService.createDevice(
                "EcoBubble Washer", "Washing Machine", "Samsung", "WW90T534", "Manual", headAdmin.getId()
        );

        String pickPayload = "{\"deviceId\": " + washer.getId() + ", \"serialNumber\": \"SN-9988\"}";

        mockMvc.perform(post("/api/devices/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/devices/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/devices/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isForbidden());

        MvcResult addedResult = mockMvc.perform(post("/api/devices/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.serialNumber").value("SN-9988"))
                .andExpect(jsonPath("$.device.brand").value("Samsung"))
                .andReturn();

        long userDeviceId = objectMapper.readTree(addedResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/devices/my")
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(userDeviceId));

        mockMvc.perform(delete("/api/devices/" + washer.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin)))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/devices/my/" + userDeviceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/devices/my/" + userDeviceId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(regularUser)))
                .andExpect(status().isNotFound());
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private User createPromotedAdmin(User headAdmin, String email, String username) {
        User created = userService.createUser(email, username, "StrongPassword1!");
        return userService.updateUserRole(created.getId(), Role.ADMIN, headAdmin.getId());
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
