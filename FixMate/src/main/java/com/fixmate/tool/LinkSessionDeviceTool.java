package com.fixmate.tool;

import com.fixmate.domain.ChatSession;
import com.fixmate.domain.Device;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.ChatRepository;
import com.fixmate.repository.UserDeviceRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class LinkSessionDeviceTool implements AgentTool {

    public static final String TOOL_NAME = "link_session_device";

    private final ChatRepository chatRepository;
    private final UserDeviceRepository userDeviceRepository;

    public LinkSessionDeviceTool(ChatRepository chatRepository, UserDeviceRepository userDeviceRepository) {
        this.chatRepository = Objects.requireNonNull(chatRepository, "chatRepository must not be null");
        this.userDeviceRepository = Objects.requireNonNull(userDeviceRepository, "userDeviceRepository must not be null");
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Links the active chat session to one of the user's registered personal devices by userDeviceId.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "userDeviceId", Map.of(
                                "type", "INTEGER",
                                "description", "ID of the user's personal device from get_user_devices"
                        )
                ),
                "required", List.of("userDeviceId")
        );
    }

    @Override
    public String execute(ToolRequest request) {
        if (request.sessionId() == null) {
            return "Cannot link a device because there is no active chat session.";
        }

        Long userDeviceId = request.getLongArgument("userDeviceId");
        if (userDeviceId == null || userDeviceId <= 0) {
            return "Please provide a valid positive userDeviceId.";
        }

        Optional<ChatSession> session = chatRepository.findSessionById(request.sessionId())
                .filter(existing -> existing.getUserId().equals(request.userId()));
        if (session.isEmpty()) {
            return "Active chat session was not found.";
        }

        Optional<UserDevice> userDevice = userDeviceRepository.findById(userDeviceId)
                .filter(owned -> owned.getUserId().equals(request.userId()));
        if (userDevice.isEmpty()) {
            return "Device with userDeviceId " + userDeviceId + " was not found in your personal device list.";
        }

        chatRepository.updateSessionDevice(request.sessionId(), userDeviceId);
        Device device = userDevice.get().getDevice();
        return "Linked this chat session to " + device.getBrand() + " " + device.getModel()
                + " (" + device.getName() + ", userDeviceId=" + userDeviceId + ").";
    }
}
