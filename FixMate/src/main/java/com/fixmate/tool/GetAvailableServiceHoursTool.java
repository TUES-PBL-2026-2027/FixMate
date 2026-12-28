package com.fixmate.tool;

import com.fixmate.service.ServiceAppointmentService;
import com.fixmate.service.exception.InvalidAppointmentInputException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class GetAvailableServiceHoursTool implements AgentTool {

    public static final String TOOL_NAME = "get_available_service_hours";
    private static final DateTimeFormatter HOUR_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final ServiceAppointmentService appointmentService;

    public GetAvailableServiceHoursTool(ServiceAppointmentService appointmentService) {
        this.appointmentService = Objects.requireNonNull(
                appointmentService,
                "appointmentService must not be null"
        );
    }

    @Override
    public String name() {
        return TOOL_NAME;
    }

    @Override
    public String description() {
        return "Lists available 1-hour repair service appointment slots for a given date (YYYY-MM-DD).";
    }

    @Override
    public Map<String, Object> parametersSchema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "date", Map.of(
                                "type", "STRING",
                                "description", "Target date in YYYY-MM-DD format"
                        )
                ),
                "required", List.of("date")
        );
    }

    @Override
    public String execute(ToolRequest request) {
        String dateStr = request.getStringArgument("date");
        if (dateStr == null) {
            return "Please provide a date in YYYY-MM-DD format.";
        }

        LocalDate date;
        try {
            date = LocalDate.parse(dateStr);
        } catch (DateTimeParseException ex) {
            return "Invalid date format. Use YYYY-MM-DD (for example, 2026-12-29).";
        }

        try {
            List<LocalTime> hours = appointmentService.getAvailableHours(date, request.userId());
            if (hours.isEmpty()) {
                return "No available service hours on " + date + ".";
            }
            String formatted = hours.stream()
                    .map(HOUR_FORMATTER::format)
                    .collect(Collectors.joining(", "));
            return "Available service hours on " + date + ": " + formatted;
        } catch (InvalidAppointmentInputException ex) {
            return ex.getMessage();
        }
    }
}
