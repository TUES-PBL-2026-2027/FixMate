package com.fixmate.service;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import com.fixmate.repository.ServiceAppointmentRepository;
import com.fixmate.repository.UserDeviceRepository;
import com.fixmate.repository.UserRepository;
import com.fixmate.service.exception.AppointmentNotFoundException;
import com.fixmate.service.exception.AppointmentSlotUnavailableException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidAppointmentInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ServiceAppointmentService {

    public static final int OPENING_HOUR = 9;
    public static final int CLOSING_HOUR_EXCLUSIVE = 17;
    public static final int MIN_LEAD_DAYS = 1;
    public static final int MAX_ISSUE_LENGTH = 500;

    private final ServiceAppointmentRepository appointmentRepository;
    private final UserDeviceRepository userDeviceRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final AppointmentEmailService appointmentEmailService;
    private final Clock clock;

    public ServiceAppointmentService(
            ServiceAppointmentRepository appointmentRepository,
            UserDeviceRepository userDeviceRepository,
            UserRepository userRepository,
            UserService userService,
            AppointmentEmailService appointmentEmailService,
            Clock clock
    ) {
        this.appointmentRepository = Objects.requireNonNull(
                appointmentRepository,
                "appointmentRepository must not be null"
        );
        this.userDeviceRepository = Objects.requireNonNull(
                userDeviceRepository,
                "userDeviceRepository must not be null"
        );
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
        this.appointmentEmailService = Objects.requireNonNull(
                appointmentEmailService,
                "appointmentEmailService must not be null"
        );
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public List<LocalTime> getAvailableHours(LocalDate date, Long requesterId) {
        if (date == null) {
            throw new InvalidAppointmentInputException("Date must not be null");
        }
        userService.requireAuthenticatedUser(requesterId);

        LocalDate earliestDate = LocalDate.now(clock).plusDays(MIN_LEAD_DAYS);
        if (date.isBefore(earliestDate)) {
            return List.of();
        }

        LocalDateTime dayStart = date.atTime(OPENING_HOUR, 0);
        LocalDateTime dayEnd = date.atTime(CLOSING_HOUR_EXCLUSIVE - 1, 0);
        Set<LocalDateTime> booked = new HashSet<>(appointmentRepository.findBookedSlotsBetween(dayStart, dayEnd));

        List<LocalTime> available = new ArrayList<>();
        for (int hour = OPENING_HOUR; hour < CLOSING_HOUR_EXCLUSIVE; hour++) {
            LocalDateTime slot = date.atTime(hour, 0);
            if (!booked.contains(slot)) {
                available.add(slot.toLocalTime());
            }
        }
        return available;
    }

    public ServiceAppointment bookAppointment(
            Long userDeviceId,
            LocalDateTime scheduledAt,
            String issueDescription,
            Long requesterId
    ) {
        User user = userService.requireStandardUser(requesterId);
        UserDevice userDevice = verifyOwnedUserDevice(userDeviceId, user.getId());
        LocalDateTime validSlot = validateSlot(scheduledAt);
        String validIssue = validateIssueDescription(issueDescription);

        if (appointmentRepository.existsBookedSlotAt(validSlot)) {
            throw new AppointmentSlotUnavailableException(validSlot);
        }

        ServiceAppointment appointment = new ServiceAppointment(
                null,
                user.getId(),
                userDeviceId,
                validSlot,
                validIssue,
                AppointmentStatus.BOOKED,
                Instant.now(clock)
        );
        ServiceAppointment saved = appointmentRepository.save(appointment);
        appointmentEmailService.sendBookingConfirmation(user, userDevice, saved);
        return saved;
    }

    public List<ServiceAppointment> getAppointments(Long requesterId) {
        User user = userService.requireAuthenticatedUser(requesterId);
        if (user.getRole().isAdminOrHigher()) {
            return appointmentRepository.findAll();
        }
        return appointmentRepository.findAllByUserId(user.getId());
    }

    public ServiceAppointment getAppointmentById(Long appointmentId, Long requesterId) {
        if (appointmentId == null || appointmentId <= 0) {
            throw new InvalidAppointmentInputException("Appointment id must be a positive number");
        }
        User user = userService.requireAuthenticatedUser(requesterId);
        ServiceAppointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(appointmentId));

        if (!user.getRole().isAdminOrHigher() && !appointment.getUserId().equals(user.getId())) {
            throw new ForbiddenException("You do not have permission to access this service appointment");
        }
        return appointment;
    }

    public ServiceAppointment updateStatus(Long appointmentId, AppointmentStatus status, Long requesterId) {
        if (appointmentId == null || appointmentId <= 0) {
            throw new InvalidAppointmentInputException("Appointment id must be a positive number");
        }
        if (status == null) {
            throw new InvalidAppointmentInputException("Status must not be null");
        }
        userService.requireAdmin(requesterId);
        ServiceAppointment existing = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(appointmentId));

        if (existing.getStatus() == status) {
            return existing;
        }
        appointmentRepository.updateStatus(appointmentId, status);
        ServiceAppointment updated = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(appointmentId));
        userRepository.findById(updated.getUserId())
                .ifPresent(owner -> appointmentEmailService.sendStatusUpdate(owner, updated));
        return updated;
    }

    public void cancelAppointment(Long appointmentId, Long requesterId) {
        ServiceAppointment appointment = getAppointmentById(appointmentId, requesterId);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return;
        }
        appointmentRepository.updateStatus(appointment.getId(), AppointmentStatus.CANCELLED);
        appointmentRepository.findById(appointment.getId()).ifPresent(updated ->
                userRepository.findById(updated.getUserId())
                        .ifPresent(owner -> appointmentEmailService.sendStatusUpdate(owner, updated))
        );
    }

    private UserDevice verifyOwnedUserDevice(Long userDeviceId, Long userId) {
        if (userDeviceId == null || userDeviceId <= 0) {
            throw new InvalidAppointmentInputException("User device id must be a positive number");
        }
        UserDevice userDevice = userDeviceRepository.findById(userDeviceId)
                .orElseThrow(() -> new UserDeviceNotFoundException(userDeviceId));
        if (!userDevice.getUserId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to book service for this device");
        }
        return userDevice;
    }

    private LocalDateTime validateSlot(LocalDateTime scheduledAt) {
        if (scheduledAt == null) {
            throw new InvalidAppointmentInputException("Scheduled date and hour must not be null");
        }
        if (scheduledAt.getMinute() != 0 || scheduledAt.getSecond() != 0 || scheduledAt.getNano() != 0) {
            throw new InvalidAppointmentInputException("Appointments must be scheduled on the exact hour (e.g. 10:00)");
        }
        int hour = scheduledAt.getHour();
        if (hour < OPENING_HOUR || hour >= CLOSING_HOUR_EXCLUSIVE) {
            throw new InvalidAppointmentInputException(
                    "Service hours are between " + OPENING_HOUR + ":00 and " + (CLOSING_HOUR_EXCLUSIVE - 1) + ":00"
            );
        }
        LocalDate earliestDate = LocalDate.now(clock).plusDays(MIN_LEAD_DAYS);
        if (scheduledAt.toLocalDate().isBefore(earliestDate)) {
            throw new InvalidAppointmentInputException(
                    "Appointments must be booked at least " + MIN_LEAD_DAYS + " day in advance"
            );
        }
        return scheduledAt;
    }

    private String validateIssueDescription(String issueDescription) {
        if (issueDescription == null || issueDescription.isBlank()) {
            throw new InvalidAppointmentInputException("Issue description must not be blank");
        }
        String trimmed = issueDescription.trim();
        if (trimmed.length() > MAX_ISSUE_LENGTH) {
            throw new InvalidAppointmentInputException(
                    "Issue description must be at most " + MAX_ISSUE_LENGTH + " characters"
            );
        }
        return trimmed;
    }
}
