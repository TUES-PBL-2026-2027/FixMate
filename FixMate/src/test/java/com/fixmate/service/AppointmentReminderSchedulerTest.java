package com.fixmate.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.Role;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.domain.User;
import com.fixmate.repository.ServiceAppointmentRepository;
import com.fixmate.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AppointmentReminderSchedulerTest {

    @Test
    void sendTodaysReminders_emailsOnlyUsersWithActiveAppointmentsToday() {
        ServiceAppointmentRepository appointmentRepository = mock(ServiceAppointmentRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AppointmentEmailService emailService = mock(AppointmentEmailService.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-28T08:00:00Z"), ZoneOffset.UTC);

        LocalDate today = LocalDate.of(2026, 12, 28);
        User alice = new User(1L, "alice@example.com", "alice", "hash", Role.USER, Instant.now(fixedClock));
        ServiceAppointment todaysBooking = new ServiceAppointment(
                10L,
                1L,
                5L,
                LocalDateTime.of(2026, 12, 28, 14, 0),
                "Error 4E",
                AppointmentStatus.BOOKED,
                Instant.now(fixedClock)
        );

        when(appointmentRepository.findActiveAppointmentsBetween(today.atStartOfDay(), today.atTime(LocalTime.MAX)))
                .thenReturn(List.of(todaysBooking));
        when(userRepository.findById(1L)).thenReturn(Optional.of(alice));

        AppointmentReminderScheduler scheduler = new AppointmentReminderScheduler(
                appointmentRepository,
                userRepository,
                emailService,
                fixedClock
        );
        scheduler.sendTodaysReminders();

        verify(emailService).sendSameDayReminder(alice, todaysBooking);
        verifyNoMoreInteractions(emailService);
    }
}
