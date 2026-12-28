package com.fixmate.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import java.time.Clock;
import java.time.LocalDate;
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
class ServiceAppointmentControllerTest {

    private final WebApplicationContext webApplicationContext;
    private final UserService userService;
    private final UserRepository userRepository;
    private final DeviceService deviceService;
    private final TokenProvider tokenProvider;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private MockMvc mockMvc;

    @Autowired
    ServiceAppointmentControllerTest(
            WebApplicationContext webApplicationContext,
            UserService userService,
            UserRepository userRepository,
            DeviceService deviceService,
            TokenProvider tokenProvider,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.webApplicationContext = webApplicationContext;
        this.userService = userService;
        this.userRepository = userRepository;
        this.deviceService = deviceService;
        this.tokenProvider = tokenProvider;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void appointments_fullFlowWithAvailabilityConflictAndCancel() throws Exception {
        User headAdmin = createHeadAdmin();
        User vesko = userService.createUser("vesko@example.com", "vesko", "StrongPassword1!");
        User other = userService.createUser("other@example.com", "other", "StrongPassword1!");
        Device washer = deviceService.createDevice(
                "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Manual", headAdmin.getId()
        );
        var veskoDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-55", vesko.getId());
        var otherDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-99", other.getId());

        LocalDate targetDate = LocalDate.now(clock).plusDays(2);
        String scheduledAt = targetDate.atTime(14, 0).toString() + ":00";

        mockMvc.perform(get("/api/appointments/availability")
                        .param("date", targetDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableHours.length()").value(8));

        MvcResult createdResult = mockMvc.perform(post("/api/appointments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userDeviceId\": " + veskoDevice.getId()
                                + ", \"scheduledAt\": \"" + scheduledAt
                                + "\", \"issueDescription\": \"Error 4E\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andReturn();

        long appointmentId = objectMapper.readTree(createdResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/appointments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(other))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userDeviceId\": " + otherDevice.getId()
                                + ", \"scheduledAt\": \"" + scheduledAt
                                + "\", \"issueDescription\": \"Same time\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/appointments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/appointments/" + appointmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(other)))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/appointments/" + appointmentId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"DONE\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/appointments/" + appointmentId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, bearer(headAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        mockMvc.perform(delete("/api/appointments/" + appointmentId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/appointments/availability")
                        .param("date", targetDate.toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(vesko)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableHours.length()").value(8));
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPassword123!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private String bearer(User user) {
        return "Bearer " + tokenProvider.generateToken(user).token();
    }
}
