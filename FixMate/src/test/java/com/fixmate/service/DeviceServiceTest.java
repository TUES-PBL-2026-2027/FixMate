package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Device;
import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.DeviceInUseException;
import com.fixmate.service.exception.DeviceNotFoundException;
import com.fixmate.service.exception.DuplicateDeviceException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidDeviceInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class DeviceServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-04-01T09:00:00Z");

    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final UserRepository userRepository;
    private UserService userService;
    private DeviceService deviceService;

    @Autowired
    DeviceServiceTest(
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository,
            UserRepository userRepository
    ) {
        this.deviceRepository = deviceRepository;
        this.userDeviceRepository = userDeviceRepository;
        this.userRepository = userRepository;
    }

    @BeforeEach
    void setUp() {
        PasswordHasher fakeHasher = new PasswordHasher() {
            @Override
            public String hash(String rawPassword) {
                return "hashed::" + rawPassword;
            }

            @Override
            public boolean matches(String rawPassword, String passwordHash) {
                return ("hashed::" + rawPassword).equals(passwordHash);
            }
        };
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        userService = new UserService(userRepository, fakeHasher, fixedClock);
        deviceService = new DeviceService(deviceRepository, userDeviceRepository, userService, fixedClock);
    }

    @Test
    void createDevice_adminAndHeadAdminCanAddDevices_regularUserForbidden() {
        User headAdmin = createHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User regularUser = userService.createUser("user1@example.com", "user1", "StrongPass1!");

        Device byHeadAdmin = deviceService.createDevice(
                "  EcoBubble Washer ", " Washing Machine ", " Samsung ", " WW90T ", "  Error 4E guide ", headAdmin.getId()
        );
        Device byAdmin = deviceService.createDevice(
                "Smart TV", "TV", "LG", "OLED55C3", "   ", admin.getId()
        );

        assertNotNull(byHeadAdmin.getId());
        assertEquals("EcoBubble Washer", byHeadAdmin.getName());
        assertEquals("Error 4E guide", byHeadAdmin.getManualText());
        assertNull(byAdmin.getManualText());

        assertThrows(
                ForbiddenException.class,
                () -> deviceService.createDevice("Toaster", "Kitchen", "Bosch", "TAT3", null, regularUser.getId())
        );
    }

    @Test
    void createDevice_duplicateBrandAndModelOrBlankFields_throwsExpectedException() {
        User headAdmin = createHeadAdmin();
        deviceService.createDevice("Washer", "Washing Machine", "Samsung", "WW90T", null, headAdmin.getId());

        assertThrows(
                DuplicateDeviceException.class,
                () -> deviceService.createDevice("Washer v2", "Washing Machine", "SAMSUNG", "ww90t", null, headAdmin.getId())
        );
        assertThrows(
                InvalidDeviceInputException.class,
                () -> deviceService.createDevice("  ", "Category", "Brand", "Model", null, headAdmin.getId())
        );
        assertThrows(
                InvalidDeviceInputException.class,
                () -> deviceService.createDevice("Name", "Category", "Brand", " ", null, headAdmin.getId())
        );
    }

    @Test
    void updateAndDeleteDevice_adminRulesAndInUseProtectionWork() {
        User headAdmin = createHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User regularUser = userService.createUser("user1@example.com", "user1", "StrongPass1!");
        Device device = deviceService.createDevice("Washer", "Laundry", "Samsung", "WW90T", null, headAdmin.getId());

        Device updated = deviceService.updateDevice(
                device.getId(), "EcoBubble Pro", "Washing Machine", "Samsung", "WW90T", "Updated manual", admin.getId()
        );
        assertEquals("EcoBubble Pro", updated.getName());
        assertEquals("Updated manual", updated.getManualText());

        assertThrows(
                ForbiddenException.class,
                () -> deviceService.updateDevice(device.getId(), "Hack", "Cat", "Brand", "Mod", null, regularUser.getId())
        );
        assertThrows(
                ForbiddenException.class,
                () -> deviceService.deleteDevice(device.getId(), regularUser.getId())
        );

        UserDevice picked = deviceService.addDeviceToUserList(device.getId(), "SN-1", regularUser.getId());
        assertThrows(DeviceInUseException.class, () -> deviceService.deleteDevice(device.getId(), headAdmin.getId()));

        deviceService.removeDeviceFromUserList(picked.getId(), regularUser.getId());
        deviceService.deleteDevice(device.getId(), headAdmin.getId());
        assertThrows(DeviceNotFoundException.class, () -> deviceService.getDeviceById(device.getId(), headAdmin.getId()));
    }

    @Test
    void personalDeviceList_standardUserCanPickListAndRemove_adminsForbidden() {
        User headAdmin = createHeadAdmin();
        User admin = createPromotedAdmin(headAdmin, "admin1@example.com", "admin1");
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice("Washer", "Laundry", "Samsung", "WW90T", "Manual", headAdmin.getId());

        assertThrows(ForbiddenException.class, () -> deviceService.addDeviceToUserList(washer.getId(), "SN-1", admin.getId()));
        assertThrows(ForbiddenException.class, () -> deviceService.addDeviceToUserList(washer.getId(), "SN-1", headAdmin.getId()));
        assertThrows(ForbiddenException.class, () -> deviceService.getUserDevices(admin.getId()));
        assertThrows(ForbiddenException.class, () -> deviceService.getUserDevices(headAdmin.getId()));

        UserDevice aliceDevice = deviceService.addDeviceToUserList(washer.getId(), "  SN-ALICE  ", alice.getId());
        UserDevice bobDevice = deviceService.addDeviceToUserList(washer.getId(), null, bob.getId());

        assertEquals("SN-ALICE", aliceDevice.getSerialNumber());
        assertEquals(FIXED_INSTANT, aliceDevice.getCreatedAt());
        assertNull(bobDevice.getSerialNumber());
        assertEquals(List.of(aliceDevice), deviceService.getUserDevices(alice.getId()));
        assertEquals(aliceDevice, deviceService.getUserDeviceById(aliceDevice.getId(), alice.getId()));

        assertThrows(ForbiddenException.class, () -> deviceService.getUserDeviceById(aliceDevice.getId(), bob.getId()));
        assertThrows(ForbiddenException.class, () -> deviceService.removeDeviceFromUserList(aliceDevice.getId(), bob.getId()));

        deviceService.removeDeviceFromUserList(aliceDevice.getId(), alice.getId());
        assertTrue(deviceService.getUserDevices(alice.getId()).isEmpty());
        assertThrows(
                UserDeviceNotFoundException.class,
                () -> deviceService.getUserDeviceById(aliceDevice.getId(), alice.getId())
        );
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }

    private User createPromotedAdmin(User headAdmin, String email, String username) {
        User created = userService.createUser(email, username, "StrongPass1!");
        return userService.updateUserRole(created.getId(), Role.ADMIN, headAdmin.getId());
    }
}
