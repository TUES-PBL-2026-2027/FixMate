package com.fixmate.tool;

import com.fixmate.domain.Device;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class GetDeviceManualTool implements AgentTool {

    public static final String TOOL_NAME = "get_device_manual";

    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;

    public GetDeviceManualTool(DeviceRepository deviceRepository, UserDeviceRepository userDeviceRepository) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.userDeviceRepository = Objects.requireNonNull(userDeviceRepository, "userDeviceRepository must not be null");
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Returns the technical manual text for a device given its deviceId or userDeviceId.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "deviceId", Map.of("type", "INTEGER", "description", "Catalog device ID"),
                        "userDeviceId", Map.of("type", "INTEGER", "description", "User's personal device entry ID")
                )
        );
    }

    @Override
    public String execute(ToolRequest request) {
        Optional<Device> device = resolveDevice(request);
        if (device.isEmpty()) {
            return "Device not found.";
        }
        Device found = device.get();
        if (found.getManualText() == null || found.getManualText().isBlank()) {
            return "No manual is stored for " + found.getBrand() + " " + found.getModel() + ".";
        }
        return "Manual for " + found.getBrand() + " " + found.getModel() + " (" + found.getName() + "):\n"
                + found.getManualText();
    }

    private Optional<Device> resolveDevice(ToolRequest request) {
        Long userDeviceId = request.getLongArgument("userDeviceId");
        if (userDeviceId != null) {
            return userDeviceRepository.findById(userDeviceId)
                    .filter(userDevice -> userDevice.getUserId().equals(request.userId()))
                    .map(UserDevice::getDevice);
        }

        Long deviceId = request.getLongArgument("deviceId");
        if (deviceId != null) {
            return deviceRepository.findById(deviceId);
        }

        List<UserDevice> ownedDevices = userDeviceRepository.findAllByUserId(request.userId());
        if (ownedDevices.size() == 1) {
            return Optional.of(ownedDevices.getFirst().getDevice());
        }
        return Optional.empty();
    }
}
