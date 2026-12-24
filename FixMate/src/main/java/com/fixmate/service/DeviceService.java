package com.fixmate.service;

import com.fixmate.domain.Device;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.service.exception.DeviceInUseException;
import com.fixmate.service.exception.DeviceNotFoundException;
import com.fixmate.service.exception.DuplicateDeviceException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidDeviceInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class DeviceService {

    public static final int MAX_FIELD_LENGTH = 255;

    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final UserService userService;
    private final Clock clock;

    public DeviceService(
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository,
            UserService userService,
            Clock clock
    ) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.userDeviceRepository = Objects.requireNonNull(userDeviceRepository, "userDeviceRepository must not be null");
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public Device createDevice(
            String name,
            String category,
            String brand,
            String model,
            String manualText,
            Long requesterId
    ) {
        userService.requireAdmin(requesterId);

        String validName = validateRequiredField(name, "Name");
        String validCategory = validateRequiredField(category, "Category");
        String validBrand = validateRequiredField(brand, "Brand");
        String validModel = validateRequiredField(model, "Model");
        String normalizedManual = normalizeOptionalText(manualText);

        if (deviceRepository.existsByBrandAndModel(validBrand, validModel)) {
            throw new DuplicateDeviceException(validBrand, validModel);
        }

        Device device = new Device(null, validName, validCategory, validBrand, validModel, normalizedManual);
        return deviceRepository.save(device);
    }

    public List<Device> getAllDevices(Long requesterId) {
        userService.requireAuthenticatedUser(requesterId);
        return deviceRepository.findAll();
    }

    public Device getDeviceById(Long deviceId, Long requesterId) {
        validateId(deviceId, "Device");
        userService.requireAuthenticatedUser(requesterId);
        return deviceRepository.findById(deviceId)
                .orElseThrow(() -> new DeviceNotFoundException(deviceId));
    }

    public Device updateDevice(
            Long deviceId,
            String name,
            String category,
            String brand,
            String model,
            String manualText,
            Long requesterId
    ) {
        validateId(deviceId, "Device");
        userService.requireAdmin(requesterId);

        if (deviceRepository.findById(deviceId).isEmpty()) {
            throw new DeviceNotFoundException(deviceId);
        }

        String validName = validateRequiredField(name, "Name");
        String validCategory = validateRequiredField(category, "Category");
        String validBrand = validateRequiredField(brand, "Brand");
        String validModel = validateRequiredField(model, "Model");
        String normalizedManual = normalizeOptionalText(manualText);

        if (deviceRepository.existsByBrandAndModelExcludingId(validBrand, validModel, deviceId)) {
            throw new DuplicateDeviceException(validBrand, validModel);
        }

        Device updated = new Device(deviceId, validName, validCategory, validBrand, validModel, normalizedManual);
        return deviceRepository.save(updated);
    }

    public void deleteDevice(Long deviceId, Long requesterId) {
        validateId(deviceId, "Device");
        userService.requireAdmin(requesterId);

        if (userDeviceRepository.existsByDeviceId(deviceId)) {
            throw new DeviceInUseException(deviceId);
        }
        boolean deleted = deviceRepository.deleteById(deviceId);
        if (!deleted) {
            throw new DeviceNotFoundException(deviceId);
        }
    }

    public UserDevice addDeviceToUserList(Long deviceId, String serialNumber, Long requesterId) {
        validateId(deviceId, "Device");
        User user = userService.requireStandardUser(requesterId);
        String validSerial = validateOptionalShortField(serialNumber, "Serial number");

        Device catalogDevice = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new DeviceNotFoundException(deviceId));

        UserDevice userDevice = new UserDevice(null, user.getId(), catalogDevice, validSerial, Instant.now(clock));
        return userDeviceRepository.save(userDevice);
    }

    public List<UserDevice> getUserDevices(Long requesterId) {
        User user = userService.requireStandardUser(requesterId);
        return userDeviceRepository.findAllByUserId(user.getId());
    }

    public UserDevice getUserDeviceById(Long userDeviceId, Long requesterId) {
        validateId(userDeviceId, "User device");
        User user = userService.requireStandardUser(requesterId);

        UserDevice userDevice = userDeviceRepository.findById(userDeviceId)
                .orElseThrow(() -> new UserDeviceNotFoundException(userDeviceId));
        if (!userDevice.getUserId().equals(user.getId())) {
            throw new ForbiddenException("You do not have permission to access this device");
        }
        return userDevice;
    }

    public void removeDeviceFromUserList(Long userDeviceId, Long requesterId) {
        validateId(userDeviceId, "User device");
        User user = userService.requireStandardUser(requesterId);

        UserDevice userDevice = userDeviceRepository.findById(userDeviceId)
                .orElseThrow(() -> new UserDeviceNotFoundException(userDeviceId));
        if (!userDevice.getUserId().equals(user.getId())) {
            throw new ForbiddenException("You do not have permission to remove this device");
        }
        userDeviceRepository.deleteById(userDeviceId);
    }

    private String validateRequiredField(String value, String fieldName) {
        String normalized = validateOptionalShortField(value, fieldName);
        if (normalized == null) {
            throw new InvalidDeviceInputException(fieldName + " must not be blank");
        }
        return normalized;
    }

    private String validateOptionalShortField(String value, String fieldName) {
        String normalized = normalizeOptionalText(value);
        if (normalized != null && normalized.length() > MAX_FIELD_LENGTH) {
            throw new InvalidDeviceInputException(fieldName + " must be at most " + MAX_FIELD_LENGTH + " characters");
        }
        return normalized;
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void validateId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new InvalidDeviceInputException(label + " id must be a positive number");
        }
    }
}
