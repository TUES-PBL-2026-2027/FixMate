package com.fixmate.tool;

import com.fixmate.domain.Device;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.UserDeviceRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class GetUserDevicesTool implements AgentTool {

    public static final String TOOL_NAME = "get_user_devices";

    private final UserDeviceRepository userDeviceRepository;

    public GetUserDevicesTool(UserDeviceRepository userDeviceRepository) {
        this.userDeviceRepository = Objects.requireNonNull(userDeviceRepository, "userDeviceRepository must not be null");
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Lists all electronic devices registered in the authenticated user's personal device list.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of("type", "OBJECT", "properties", Map.of());
    }

    @Override
    public String execute(ToolRequest request) {
        List<UserDevice> userDevices = userDeviceRepository.findAllByUserId(request.userId());
        if (userDevices.isEmpty()) {
            return "The user has no devices registered in their personal list yet.";
        }
        return userDevices.stream()
                .map(this::formatUserDevice)
                .collect(Collectors.joining("\n"));
    }

    private String formatUserDevice(UserDevice userDevice) {
        Device device = userDevice.getDevice();
        String serialPart = userDevice.getSerialNumber() != null
                ? ", serialNumber=" + userDevice.getSerialNumber()
                : "";
        return "- userDeviceId=" + userDevice.getId()
                + ", deviceId=" + device.getId()
                + ", name=" + device.getName()
                + ", category=" + device.getCategory()
                + ", brand=" + device.getBrand()
                + ", model=" + device.getModel()
                + serialPart;
    }
}
