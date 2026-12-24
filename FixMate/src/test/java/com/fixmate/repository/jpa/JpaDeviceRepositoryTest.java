package com.fixmate.repository.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.Device;
import com.fixmate.domain.Role;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.DeviceRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class JpaDeviceRepositoryTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-03-10T10:00:00Z");

    private final DeviceRepository deviceRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final UserRepository userRepository;

    @Autowired
    JpaDeviceRepositoryTest(
            DeviceRepository deviceRepository,
            UserDeviceRepository userDeviceRepository,
            UserRepository userRepository
    ) {
        this.deviceRepository = deviceRepository;
        this.userDeviceRepository = userDeviceRepository;
        this.userRepository = userRepository;
    }

    @Test
    void saveAndFindDevice_persistsAllFieldsAndChecksBrandModelCaseInsensitively() {
        Device saved = deviceRepository.save(
                new Device(null, "EcoBubble Washer", "Washing Machine", "Samsung", "WW90T", "Error 4E: check water")
        );

        assertNotNull(saved.getId());
        assertEquals(saved, deviceRepository.findById(saved.getId()).orElseThrow());
        assertTrue(deviceRepository.existsByBrandAndModel("SAMSUNG", "ww90t"));
        assertFalse(deviceRepository.existsByBrandAndModelExcludingId("SAMSUNG", "ww90t", saved.getId()));
    }

    @Test
    void userDevices_supportsManyToManyLinkAndLookupByUserId() {
        User alice = userRepository.save(new User(null, "alice@example.com", "alice", "hash", Role.USER, FIXED_TIME));
        User bob = userRepository.save(new User(null, "bob@example.com", "bob", "hash", Role.USER, FIXED_TIME));
        Device washer = deviceRepository.save(
                new Device(null, "EcoBubble Washer", "Washing Machine", "Samsung", "WW90T", "Manual")
        );

        UserDevice aliceWasher = userDeviceRepository.save(
                new UserDevice(null, alice.getId(), washer, "SN-ALICE-1", FIXED_TIME)
        );
        UserDevice bobWasher = userDeviceRepository.save(
                new UserDevice(null, bob.getId(), washer, "SN-BOB-1", FIXED_TIME)
        );

        assertTrue(userDeviceRepository.existsByDeviceId(washer.getId()));
        assertEquals(List.of(aliceWasher), userDeviceRepository.findAllByUserId(alice.getId()));
        assertEquals(List.of(bobWasher), userDeviceRepository.findAllByUserId(bob.getId()));

        assertTrue(userDeviceRepository.deleteById(aliceWasher.getId()));
        assertTrue(userDeviceRepository.findAllByUserId(alice.getId()).isEmpty());
        assertTrue(userDeviceRepository.existsByDeviceId(washer.getId()));

        assertTrue(userDeviceRepository.deleteById(bobWasher.getId()));
        assertFalse(userDeviceRepository.existsByDeviceId(washer.getId()));
    }
}
