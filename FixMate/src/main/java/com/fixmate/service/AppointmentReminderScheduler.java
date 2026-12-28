package com.fixmate.service;

import com.fixmate.domain.ServiceAppointment;
import com.fixmate.repository.ServiceAppointmentRepository;
import com.fixmate.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AppointmentReminderScheduler {

    private final ServiceAppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final AppointmentEmailService appointmentEmailService;
    private final Clock clock;

    public AppointmentReminderScheduler(
            ServiceAppointmentRepository appointmentRepository,
            UserRepository userRepository,
            AppointmentEmailService appointmentEmailService,
            Clock clock
    ) {
        this.appointmentRepository = Objects.requireNonNull(
                appointmentRepository,
                "appointmentRepository must not be null"
        );
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.appointmentEmailService = Objects.requireNonNull(
                appointmentEmailService,
                "appointmentEmailService must not be null"
        );
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Scheduled(cron = "${fixmate.mail.reminder-cron:0 0 8 * * *}")
    public void sendTodaysReminders() {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);

        List<ServiceAppointment> todaysAppointments = appointmentRepository.findActiveAppointmentsBetween(
                startOfDay,
                endOfDay
        );
        for (ServiceAppointment appointment : todaysAppointments) {
            userRepository.findById(appointment.getUserId())
                    .ifPresent(user -> appointmentEmailService.sendSameDayReminder(user, appointment));
        }
    }
}
