package com.fixmate.tool;

import com.fixmate.domain.ChatSession;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.repository.ChatRepository;
import com.fixmate.service.ServiceAppointmentService;
import com.fixmate.service.exception.AppointmentSlotUnavailableException;
import com.fixmate.service.exception.ForbiddenException;
import com.fixmate.service.exception.InvalidAppointmentInputException;
import com.fixmate.service.exception.UserDeviceNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class BookServiceAppointmentTool implements AgentTool {

    public static final String TOOL_NAME = "book_service_appointment";
    private static final DateTimeFormatter HOUR_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final ServiceAppointmentService appointmentService;
    private final ChatRepository chatRepository;

    public BookServiceAppointmentTool(
            ServiceAppointmentService appointmentService,
            ChatRepository chatRepository
    ) {
        this.appointmentService = Objects.requireNonNull(
                appointmentService,
                "appointmentService must not be null"
        );
        this.chatRepository = Objects.requireNonNull(chatRepository, "chatRepository must not be null");
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Books a repair service appointment for the user's device. "
                + "ONLY call this after you have checked available hours, asked the user to confirm an available hour, "
                + "and received explicit approval from the user.";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "userDeviceId", Map.of(
                                "type", "INTEGER",
                                "description", "ID of the user's personal device (optional if already linked to the chat session)"
                        ),
                        "date", Map.of(
                                "type", "STRING",
                                "description", "Appointment date in YYYY-MM-DD format"
                        ),
                        "hour", Map.of(
                                "type", "STRING",
                                "description", "Approved appointment hour in HH:mm format (e.g. 10:00)"
                        ),
                        "issueDescription", Map.of(
                                "type", "STRING",
                                "description", "Short description of the device issue"
                        ),
                        "userApproved", Map.of(
                                "type", "BOOLEAN",
                                "description", "Must be true ONLY after the user explicitly approved the proposed date and hour"
                        )
                ),
                "required", List.of("date", "hour", "issueDescription", "userApproved")
        );
    }

    @Override
    public String execute(ToolRequest request) {
        if (!Boolean.TRUE.equals(request.getBooleanArgument("userApproved"))) {
            return "Appointment was NOT booked because the user has not approved the date and hour yet. "
                    + "Ask the user to approve an available hour first.";
        }

        Long userDeviceId = resolveUserDeviceId(request);
        if (userDeviceId == null) {
            return "Please specify which registered device (userDeviceId) this appointment is for.";
        }

        String dateStr = request.getStringArgument("date");
        String hourStr = request.getStringArgument("hour");
        String issue = request.getStringArgument("issueDescription");
        if (dateStr == null || hourStr == null || issue == null) {
            return "date, hour, and issueDescription are all required to book an appointment.";
        }

        LocalDateTime scheduledAt;
        try {
            LocalDate date = LocalDate.parse(dateStr);
            LocalTime time = LocalTime.parse(hourStr);
            scheduledAt = LocalDateTime.of(date, time);
        } catch (DateTimeParseException ex) {
            return "Invalid date or hour format. Use YYYY-MM-DD for date and HH:mm for hour (e.g. 10:00).";
        }

        try {
            ServiceAppointment booked = appointmentService.bookAppointment(
                    userDeviceId,
                    scheduledAt,
                    issue,
                    request.userId()
            );
            return "Booked service appointment #" + booked.getId()
                    + " for userDeviceId=" + booked.getUserDeviceId()
                    + " on " + booked.getScheduledAt().toLocalDate()
                    + " at " + HOUR_FORMATTER.format(booked.getScheduledAt().toLocalTime())
                    + " (" + booked.getIssueDescription() + ").";
        } catch (InvalidAppointmentInputException
                 | AppointmentSlotUnavailableException
                 | UserDeviceNotFoundException
                 | ForbiddenException ex) {
            return "Could not book appointment: " + ex.getMessage();
        }
    }

    private Long resolveUserDeviceId(ToolRequest request) {
        Long explicit = request.getLongArgument("userDeviceId");
        if (explicit != null) {
            return explicit;
        }
        if (request.sessionId() == null) {
            return null;
        }
        return chatRepository.findSessionById(request.sessionId())
                .filter(session -> session.getUserId().equals(request.userId()))
                .map(ChatSession::getUserDeviceId)
                .orElse(null);
    }
}
