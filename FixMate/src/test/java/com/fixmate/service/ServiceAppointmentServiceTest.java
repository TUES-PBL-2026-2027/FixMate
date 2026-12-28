package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.Device;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.AppointmentSlotUnavailableException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidAppointmentInputException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ServiceAppointmentServiceTest {

    private final ServiceAppointmentService appointmentService;
    private final UserService userService;
    private final DeviceService deviceService;
    private final UserRepository userRepository;
    private final Clock clock;

    @Autowired
    ServiceAppointmentServiceTest(
            ServiceAppointmentService appointmentService,
            UserService userService,
            DeviceService deviceService,
            UserRepository userRepository,
            Clock clock
    ) {
        this.appointmentService = appointmentService;
        this.userService = userService;
        this.deviceService = deviceService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Test
    void bookAndCancelAppointment_updatesAvailabilityAndEnforcesConflicts() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice("EcoBubble", "Laundry", "Samsung", "WW90T", "Manual", headAdmin.getId());
        UserDevice aliceDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-1", alice.getId());
        UserDevice bobDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-2", bob.getId());

        LocalDate targetDate = LocalDate.now(clock).plusDays(2);
        List<LocalTime> initialSlots = appointmentService.getAvailableHours(targetDate, alice.getId());
        assertEquals(8, initialSlots.size());
        assertTrue(initialSlots.contains(LocalTime.of(10, 0)));

        LocalDateTime slot10 = targetDate.atTime(10, 0);
        ServiceAppointment booked = appointmentService.bookAppointment(
                aliceDevice.getId(),
                slot10,
                "Error 4E water supply",
                alice.getId()
        );
        assertNotNull(booked.getId());
        assertEquals(AppointmentStatus.BOOKED, booked.getStatus());

        assertFalse(appointmentService.getAvailableHours(targetDate, bob.getId()).contains(LocalTime.of(10, 0)));
        assertThrows(
                AppointmentSlotUnavailableException.class,
                () -> appointmentService.bookAppointment(bobDevice.getId(), slot10, "Same slot", bob.getId())
        );
        assertThrows(
                ForbiddenException.class,
                () -> appointmentService.getAppointmentById(booked.getId(), bob.getId())
        );

        appointmentService.cancelAppointment(booked.getId(), alice.getId());
        assertEquals(AppointmentStatus.CANCELLED, appointmentService.getAppointmentById(booked.getId(), alice.getId()).getStatus());
        assertTrue(appointmentService.getAvailableHours(targetDate, bob.getId()).contains(LocalTime.of(10, 0)));
    }

    @Test
    void bookAppointment_invalidHoursPastOrNonOwnedDevice_throwsExpectedException() {
        User headAdmin = createHeadAdmin();
        User alice = userService.createUser("alice@example.com", "alice", "StrongPass1!");
        User bob = userService.createUser("bob@example.com", "bob", "StrongPass1!");
        Device washer = deviceService.createDevice("EcoBubble", "Laundry", "Samsung", "WW90T", "Manual", headAdmin.getId());
        UserDevice aliceDevice = deviceService.addDeviceToUserList(washer.getId(), "SN-1", alice.getId());

        LocalDate futureDate = LocalDate.now(clock).plusDays(2);
        assertThrows(
                InvalidAppointmentInputException.class,
                () -> appointmentService.bookAppointment(aliceDevice.getId(), futureDate.atTime(10, 30), "Issue", alice.getId())
        );
        assertThrows(
                InvalidAppointmentInputException.class,
                () -> appointmentService.bookAppointment(aliceDevice.getId(), futureDate.atTime(8, 0), "Issue", alice.getId())
        );
        assertThrows(
                InvalidAppointmentInputException.class,
                () -> appointmentService.bookAppointment(
                        aliceDevice.getId(),
                        LocalDate.now(clock).atTime(16, 0),
                        "Issue",
                        alice.getId()
                )
        );
        assertEquals(List.of(), appointmentService.getAvailableHours(LocalDate.now(clock), alice.getId()));
        assertThrows(
                InvalidAppointmentInputException.class,
                () -> appointmentService.bookAppointment(
                        aliceDevice.getId(),
                        LocalDate.now(clock).minusDays(1).atTime(10, 0),
                        "Issue",
                        alice.getId()
                )
        );
        assertThrows(
                ForbiddenException.class,
                () -> appointmentService.bookAppointment(aliceDevice.getId(), futureDate.atTime(11, 0), "Issue", bob.getId())
        );
    }

    private User createHeadAdmin() {
        userService.createHeadAdminIfMissing("admin@fixmate.local", "head_admin", "AdminPass1!");
        return userRepository.findByEmail("admin@fixmate.local").orElseThrow();
    }
}
