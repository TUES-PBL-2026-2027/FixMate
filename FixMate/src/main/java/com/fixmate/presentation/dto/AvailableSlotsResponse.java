package com.fixmate.presentation.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record AvailableSlotsResponse(
        LocalDate date,
        List<String> availableHours
) {

    private static final DateTimeFormatter HOUR_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public static AvailableSlotsResponse from(LocalDate date, List<LocalTime> hours) {
        List<String> formatted = hours.stream()
                .map(HOUR_FORMATTER::format)
                .toList();
        return new AvailableSlotsResponse(date, formatted);
    }
}
