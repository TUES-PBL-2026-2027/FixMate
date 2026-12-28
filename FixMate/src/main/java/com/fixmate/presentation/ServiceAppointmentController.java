package com.fixmate.presentation;

import com.fixmate.domain.ServiceAppointment;
import com.fixmate.presentation.dto.AvailableSlotsResponse;
import com.fixmate.presentation.dto.CreateAppointmentRequest;
import com.fixmate.presentation.dto.ServiceAppointmentResponse;
import com.fixmate.presentation.dto.UpdateAppointmentStatusRequest;
import com.fixmate.service.ServiceAppointmentService;
import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/appointments")
public class ServiceAppointmentController {

    private final ServiceAppointmentService appointmentService;

    public ServiceAppointmentController(ServiceAppointmentService appointmentService) {
        this.appointmentService = Objects.requireNonNull(
                appointmentService,
                "appointmentService must not be null"
        );
    }

    @GetMapping("/availability")
    public ResponseEntity<AvailableSlotsResponse> getAvailability(
            @RequestParam LocalDate date,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<LocalTime> hours = appointmentService.getAvailableHours(date, requesterId);
        return ResponseEntity.ok(AvailableSlotsResponse.from(date, hours));
    }

    @PostMapping
    public ResponseEntity<ServiceAppointmentResponse> bookAppointment(
            @RequestBody CreateAppointmentRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ServiceAppointment created = appointmentService.bookAppointment(
                request.userDeviceId(),
                request.scheduledAt(),
                request.issueDescription(),
                requesterId
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(ServiceAppointmentResponse.from(created));
    }

    @GetMapping
    public ResponseEntity<List<ServiceAppointmentResponse>> getAppointments(
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        List<ServiceAppointmentResponse> appointments = appointmentService.getAppointments(requesterId).stream()
                .map(ServiceAppointmentResponse::from)
                .toList();
        return ResponseEntity.ok(appointments);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ServiceAppointmentResponse> getAppointmentById(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ServiceAppointment appointment = appointmentService.getAppointmentById(id, requesterId);
        return ResponseEntity.ok(ServiceAppointmentResponse.from(appointment));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ServiceAppointmentResponse> updateAppointmentStatus(
            @PathVariable Long id,
            @RequestBody UpdateAppointmentStatusRequest request,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        ServiceAppointment updated = appointmentService.updateStatus(id, request.status(), requesterId);
        return ResponseEntity.ok(ServiceAppointmentResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelAppointment(
            @PathVariable Long id,
            @RequestAttribute(JwtAuthenticationInterceptor.AUTHENTICATED_USER_ID_ATTRIBUTE) Long requesterId
    ) {
        appointmentService.cancelAppointment(id, requesterId);
        return ResponseEntity.noContent().build();
    }
}
