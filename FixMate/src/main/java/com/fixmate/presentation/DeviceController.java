package com.fixmate.presentation;

import com.fixmate.domain.Device;
import com.fixmate.domain.UserDevice;
import com.fixmate.presentation.dto.AddUserDeviceRequest;
import com.fixmate.presentation.dto.DeviceRequest;
import com.fixmate.presentation.dto.DeviceResponse;
import com.fixmate.presentation.dto.UserDeviceResponse;
import com.fixmate.service.DeviceService;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = Objects.requireNonNull(deviceService, "deviceService must not be null");
    }

    @PostMapping
    public ResponseEntity<DeviceResponse> createDevice(
            @RequestBody DeviceRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        Device created = deviceService.createDevice(
                request.name(),
                request.category(),
                request.brand(),
                request.model(),
                request.manualText(),
                requesterId
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(DeviceResponse.from(created));
    }

    @GetMapping
    public ResponseEntity<List<DeviceResponse>> getAllDevices(
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<DeviceResponse> devices = deviceService.getAllDevices(requesterId).stream()
                .map(DeviceResponse::from)
                .toList();
        return ResponseEntity.ok(devices);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeviceResponse> getDeviceById(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        Device device = deviceService.getDeviceById(id, requesterId);
        return ResponseEntity.ok(DeviceResponse.from(device));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeviceResponse> updateDevice(
            @PathVariable Long id,
            @RequestBody DeviceRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        Device updated = deviceService.updateDevice(
                id,
                request.name(),
                request.category(),
                request.brand(),
                request.model(),
                request.manualText(),
                requesterId
        );
        return ResponseEntity.ok(DeviceResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDevice(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        deviceService.deleteDevice(id, requesterId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/my")
    public ResponseEntity<UserDeviceResponse> addDeviceToMyList(
            @RequestBody AddUserDeviceRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        UserDevice added = deviceService.addDeviceToUserList(
                request.deviceId(),
                request.serialNumber(),
                requesterId
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(added.getId())
                .toUri();
        return ResponseEntity.created(location).body(UserDeviceResponse.from(added));
    }

    @GetMapping("/my")
    public ResponseEntity<List<UserDeviceResponse>> getMyDevices(
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<UserDeviceResponse> userDevices = deviceService.getUserDevices(requesterId).stream()
                .map(UserDeviceResponse::from)
                .toList();
        return ResponseEntity.ok(userDevices);
    }

    @GetMapping("/my/{id}")
    public ResponseEntity<UserDeviceResponse> getMyDeviceById(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        UserDevice userDevice = deviceService.getUserDeviceById(id, requesterId);
        return ResponseEntity.ok(UserDeviceResponse.from(userDevice));
    }

    @DeleteMapping("/my/{id}")
    public ResponseEntity<Void> removeDeviceFromMyList(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        deviceService.removeDeviceFromUserList(id, requesterId);
        return ResponseEntity.noContent().build();
    }
}
