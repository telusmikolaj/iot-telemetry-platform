package com.iot.notification.channel;

import com.iot.common.event.Alert;
import com.iot.common.model.AlertSeverity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@ConditionalOnProperty(name = "notification.webhook.url")
public class WebhookNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(WebhookNotificationChannel.class);

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${notification.webhook.url}")
    private String webhookUrl;

    @Override
    public boolean supports(AlertSeverity severity) {
        return true;
    }

    @Override
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))
    public void send(Alert alert) {
        restTemplate.postForEntity(webhookUrl, alert, Void.class);
        log.info("Webhook sent for alert: [{}] {}", alert.severity(), alert.deviceId());
    }

    @Recover
    public void recover(Exception ex, Alert alert) {
        log.error("Failed to send webhook for alert [{}] {} after retries: {}",
                alert.severity(), alert.deviceId(), ex.getMessage());
    }
}