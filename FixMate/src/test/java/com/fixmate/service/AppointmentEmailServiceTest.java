package com.fixmate.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fixmate.domain.AppointmentStatus;
import com.fixmate.domain.Device;
import com.fixmate.domain.Role;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import java.time.Instant;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class AppointmentEmailServiceTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-12-28T10:00:00Z");

    @Test
    void sendBookingConfirmation_sendsFormattedEmailWhenConfigured() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        AppointmentEmailService emailService = new AppointmentEmailService(
                providerOf(mailSender),
                true,
                "fixmate@gmail.com",
                "app-pass"
        );

        User user = new User(1L, "vesko@example.com", "vesko", "hash", Role.USER, FIXED_TIME);
        Device device = new Device(2L, "EcoBubble", "Washer", "Samsung", "WW90T", "Manual");
        UserDevice userDevice = new UserDevice(3L, 1L, device, "SN-1", FIXED_TIME);
        ServiceAppointment appointment = new ServiceAppointment(
                10L, 1L, 3L, LocalDateTime.of(2026, 12, 29, 11, 0), "Error 4E", AppointmentStatus.BOOKED, FIXED_TIME
        );

        emailService.sendBookingConfirmation(user, userDevice, appointment);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        assertEquals("fixmate@gmail.com", sent.getFrom());
        assertEquals("vesko@example.com", sent.getTo()[0]);
        assertTrue(sent.getSubject().contains("#10"));
        assertTrue(sent.getText().contains("Samsung WW90T"));
        assertTrue(sent.getText().contains("2026-12-29 11:00"));
    }

    @Test
    void sendStatusUpdate_skipsWhenDisabledAndSwallowsMailExceptions() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        AppointmentEmailService disabledService = new AppointmentEmailService(
                providerOf(mailSender),
                false,
                "fixmate@gmail.com",
                "app-pass"
        );
        User user = new User(1L, "vesko@example.com", "vesko", "hash", Role.USER, FIXED_TIME);
        ServiceAppointment appointment = new ServiceAppointment(
                10L, 1L, 3L, LocalDateTime.of(2026, 12, 29, 11, 0), "Error 4E", AppointmentStatus.DONE, FIXED_TIME
        );

        disabledService.sendStatusUpdate(user, appointment);
        verify(mailSender, never()).send(any(SimpleMailMessage.class));

        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));
        AppointmentEmailService enabledService = new AppointmentEmailService(
                providerOf(mailSender),
                true,
                "fixmate@gmail.com",
                "app-pass"
        );
        assertDoesNotThrow(() -> enabledService.sendStatusUpdate(user, appointment));
    }

    private ObjectProvider<JavaMailSender> providerOf(JavaMailSender mailSender) {
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        org.mockito.Mockito.when(provider.getIfAvailable()).thenReturn(mailSender);
        return provider;
    }
}
