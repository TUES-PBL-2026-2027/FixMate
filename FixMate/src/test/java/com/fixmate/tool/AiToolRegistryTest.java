package com.fixmate.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.ChatSession;
import com.fixmate.domain.Device;
import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.ChatRepository;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class AiToolRegistryTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-04-05T10:00:00Z");

    private final AiToolRegistry toolRegistry;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final ChatRepository chatRepository;

    @Autowired
    AiToolRegistryTest(
            AiToolRegistry toolRegistry,
            UserRepository userRepository,
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository,
            ChatRepository chatRepository
    ) {
        this.toolRegistry = toolRegistry;
        this.userRepository = userRepository;
        this.deviceRepository = deviceRepository;
        this.userDeviceRepository = userDeviceRepository;
        this.chatRepository = chatRepository;
    }

    @Test
    void registry_registersAllFourCommandToolsAndExecutesThem() {
        User alice = userRepository.save(new User(null, "alice@example.com", "alice", "hash", Role.USER, FIXED_TIME));
        User bob = userRepository.save(new User(null, "bob@example.com", "bob", "hash", Role.USER, FIXED_TIME));
        Device washer = deviceRepository.save(
                new Device(null, "EcoBubble", "Washing Machine", "Samsung", "WW90T", "Error 4E: open the water tap.")
        );
        UserDevice aliceWasher = userDeviceRepository.save(
                new UserDevice(null, alice.getId(), washer, "SN-777", FIXED_TIME)
        );
        ChatSession session = chatRepository.saveSession(
                new ChatSession(null, alice.getId(), null, "New Chat", FIXED_TIME)
        );

        assertTrue(toolRegistry.hasTool(GetUserInfoTool.TOOL_NAME));
        assertTrue(toolRegistry.hasTool(GetUserDevicesTool.TOOL_NAME));
        assertTrue(toolRegistry.hasTool(GetDeviceManualTool.TOOL_NAME));
        assertTrue(toolRegistry.hasTool(LinkSessionDeviceTool.TOOL_NAME));
        assertTrue(toolRegistry.hasTool(GetAvailableServiceHoursTool.TOOL_NAME));
        assertTrue(toolRegistry.hasTool(BookServiceAppointmentTool.TOOL_NAME));

        String userInfo = toolRegistry.execute(GetUserInfoTool.TOOL_NAME, new ToolRequest(alice.getId(), Map.of()));
        assertTrue(userInfo.contains("alice"));

        String devices = toolRegistry.execute(GetUserDevicesTool.TOOL_NAME, new ToolRequest(alice.getId(), Map.of()));
        assertTrue(devices.contains("EcoBubble"));
        assertTrue(devices.contains("SN-777"));

        String manual = toolRegistry.execute(
                GetDeviceManualTool.TOOL_NAME,
                new ToolRequest(alice.getId(), Map.of("userDeviceId", aliceWasher.getId()))
        );
        assertTrue(manual.contains("Error 4E: open the water tap."));

        String forbiddenManual = toolRegistry.execute(
                GetDeviceManualTool.TOOL_NAME,
                new ToolRequest(bob.getId(), Map.of("userDeviceId", aliceWasher.getId()))
        );
        assertEquals("Device not found.", forbiddenManual);

        String linked = toolRegistry.execute(
                LinkSessionDeviceTool.TOOL_NAME,
                new ToolRequest(alice.getId(), session.getId(), Map.of("userDeviceId", aliceWasher.getId()))
        );
        assertTrue(linked.contains("Linked this chat session"));
        assertEquals(aliceWasher.getId(), chatRepository.findSessionById(session.getId()).orElseThrow().getUserDeviceId());

        String noSession = toolRegistry.execute(
                LinkSessionDeviceTool.TOOL_NAME,
                new ToolRequest(alice.getId(), null, Map.of("userDeviceId", aliceWasher.getId()))
        );
        assertTrue(noSession.contains("no active chat session"));

        LocalDate targetDate = LocalDate.now(ZoneOffset.UTC).plusDays(2);
        String availability = toolRegistry.execute(
                GetAvailableServiceHoursTool.TOOL_NAME,
                new ToolRequest(alice.getId(), session.getId(), Map.of("date", targetDate.toString()))
        );
        assertTrue(availability.contains("10:00"));

        String unapprovedBooking = toolRegistry.execute(
                BookServiceAppointmentTool.TOOL_NAME,
                new ToolRequest(
                        alice.getId(),
                        session.getId(),
                        Map.of(
                                "date", targetDate.toString(),
                                "hour", "10:00",
                                "issueDescription", "Error 4E",
                                "userApproved", false
                        )
                )
        );
        assertTrue(unapprovedBooking.contains("NOT booked"));

        String approvedBooking = toolRegistry.execute(
                BookServiceAppointmentTool.TOOL_NAME,
                new ToolRequest(
                        alice.getId(),
                        session.getId(),
                        Map.of(
                                "date", targetDate.toString(),
                                "hour", "10:00",
                                "issueDescription", "Error 4E",
                                "userApproved", true
                        )
                )
        );
        assertTrue(approvedBooking.contains("Booked service appointment #"));
        assertTrue(approvedBooking.contains("10:00"));

        String availabilityAfterBooking = toolRegistry.execute(
                GetAvailableServiceHoursTool.TOOL_NAME,
                new ToolRequest(alice.getId(), session.getId(), Map.of("date", targetDate.toString()))
        );
        assertTrue(!availabilityAfterBooking.contains("10:00"));
    }

    @Test
    void registry_unknownToolReturnsFriendlyMessageAndRejectsDuplicates() {
        String output = toolRegistry.execute("non_existent_tool", new ToolRequest(1L, Map.of()));
        assertEquals("Unknown tool: non_existent_tool", output);

        AgentTool duplicate = new GetUserInfoTool(userRepository);
        assertThrows(
                IllegalStateException.class,
                () -> new AiToolRegistry(List.of(duplicate, new GetUserInfoTool(userRepository)))
        );
    }
}
