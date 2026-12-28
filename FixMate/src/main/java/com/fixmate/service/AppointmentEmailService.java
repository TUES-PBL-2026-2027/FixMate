package com.fixmate.service;

import com.fixmate.domain.Device;
import com.fixmate.domain.ServiceAppointment;
import com.fixmate.domain.User;
import com.fixmate.domain.UserDevice;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AppointmentEmailService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AppointmentEmailService.class);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String fromAddress;
    private final String mailPassword;

    public AppointmentEmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${fixmate.mail.enabled:true}") boolean enabled,
            @Value("${spring.mail.username:}") String fromAddress,
            @Value("${spring.mail.password:}") String mailPassword
    ) {
        this.mailSenderProvider = Objects.requireNonNull(mailSenderProvider, "mailSenderProvider must not be null");
        this.enabled = enabled;
        this.fromAddress = fromAddress == null ? "" : fromAddress.trim();
        this.mailPassword = mailPassword == null ? "" : mailPassword.trim();
    }

    public void sendBookingConfirmation(User user, UserDevice userDevice, ServiceAppointment appointment) {
        Device device = userDevice.getDevice();
        String subject = "FixMate Appointment Confirmed (#" + appointment.getId() + ")";
        String body = "Hi " + user.getUsername() + ",\n\n"
                + "Your repair service appointment has been booked.\n\n"
                + "Appointment ID: #" + appointment.getId() + "\n"
                + "Device: " + device.getBrand() + " " + device.getModel() + " (" + device.getName() + ")\n"
                + "Scheduled At: " + DATE_TIME_FORMATTER.format(appointment.getScheduledAt()) + "\n"
                + "Issue: " + appointment.getIssueDescription() + "\n"
                + "Status: " + appointment.getStatus() + "\n\n"
                + "Best regards,\nFixMate";
        sendEmail(user.getEmail(), subject, body);
    }

    public void sendStatusUpdate(User user, ServiceAppointment appointment) {
        String subject = "FixMate Appointment #" + appointment.getId() + " - " + appointment.getStatus();
        String body = "Hi " + user.getUsername() + ",\n\n"
                + "Your repair service appointment #" + appointment.getId()
                + " scheduled for " + DATE_TIME_FORMATTER.format(appointment.getScheduledAt())
                + " now has status: " + appointment.getStatus() + ".\n\n"
                + "Best regards,\nFixMate";
        sendEmail(user.getEmail(), subject, body);
    }

    public void sendSameDayReminder(User user, ServiceAppointment appointment) {
        String subject = "FixMate Reminder: Appointment #" + appointment.getId() + " Today";
        String body = "Hi " + user.getUsername() + ",\n\n"
                + "This is a reminder that you have a repair service appointment today at "
                + DATE_TIME_FORMATTER.format(appointment.getScheduledAt()) + ".\n"
                + "Issue: " + appointment.getIssueDescription() + "\n"
                + "Status: " + appointment.getStatus() + "\n\n"
                + "Best regards,\nFixMate";
        sendEmail(user.getEmail(), subject, body);
    }

    private void sendEmail(String toAddress, String subject, String body) {
        if (!enabled || fromAddress.isBlank() || mailPassword.isBlank()) {
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toAddress);
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            LOGGER.warn("Failed to send appointment email to {}: {}", toAddress, ex.getMessage());
        }
    }
}
