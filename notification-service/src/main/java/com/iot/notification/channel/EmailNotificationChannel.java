package com.iot.notification.channel;

import com.iot.common.event.Alert;
import com.iot.common.model.AlertSeverity;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class EmailNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationChannel.class);
    private static final Set<AlertSeverity> SUPPORTED = Set.of(AlertSeverity.WARNING, AlertSeverity.CRITICAL);

    private final JavaMailSender mailSender;

    @Value("${notification.email.to:admin@iot-platform.local}")
    private String recipientEmail;

    @Value("${notification.email.from:alerts@iot-platform.local}")
    private String fromEmail;

    @Override
    public boolean supports(AlertSeverity severity) {
        return SUPPORTED.contains(severity);
    }

    @Override
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    public void send(Alert alert) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(recipientEmail);
        message.setSubject(String.format("[%s] IoT Alert: %s - %s",
                alert.severity(), alert.deviceId(), alert.metricType()));
        message.setText(String.format(
                "Alert Details:\n\nDevice: %s\nMetric: %s\nValue: %.2f\nSeverity: %s\nTime: %s\n\nMessage: %s",
                alert.deviceId(), alert.metricType(), alert.value(),
                alert.severity(), alert.timestamp(), alert.message()
        ));
        mailSender.send(message);
        log.info("Email sent for alert: [{}] {}", alert.severity(), alert.deviceId());
    }

    @Recover
    public void recover(Exception ex, Alert alert) {
        log.error("Failed to send email for alert [{}] {} after retries: {}",
                alert.severity(), alert.deviceId(), ex.getMessage());
    }
}