package com.iot.notification.consumer;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.Alert;
import com.iot.notification.channel.NotificationChannel;
import com.iot.notification.service.NotificationDedupService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final List<NotificationChannel> channels;
    private final NotificationDedupService notificationDedupService;
    private final KafkaTemplate<String, Object> dltKafkaTemplate;
    private final MeterRegistry meterRegistry;

    @KafkaListener(topics = KafkaTopics.ALERTS, groupId = "notification-service")
    public void consume(Alert alert) {
        if (!isValid(alert)) {
            routeToDlt(alert, "Invalid alert payload");
            return;
        }

        if (!notificationDedupService.shouldProcess(alert)) {
            log.debug("Skipping duplicate notification for alert {} {}", alert.deviceId(), alert.metricType());
            countNotification("deduplicated", "all");
            return;
        }

        log.info("Received alert: [{}] {} - {}", alert.severity(), alert.deviceId(), alert.message());

        channels.stream()
                .filter(channel -> channel.supports(alert.severity()))
                .forEach(channel -> {
                    String channelName = channelName(channel);
                    try {
                        channel.send(alert);
                        countNotification("success", channelName);
                    } catch (Exception ex) {
                        log.error("Channel {} failed for alert {}: {}",
                                channelName, alert.deviceId(), ex.getMessage());
                        countNotification("failure", channelName);
                    }
                });
    }

    private boolean isValid(Alert alert) {
        return alert != null
                && StringUtils.hasText(alert.deviceId())
                && StringUtils.hasText(alert.metricType())
                && alert.timestamp() != null
                && alert.severity() != null
                && !Double.isNaN(alert.value())
                && !Double.isInfinite(alert.value());
    }

    private void routeToDlt(Alert alert, String reason) {
        log.warn("Routing invalid alert to DLT. reason='{}', alert={}", reason, alert);
        dltKafkaTemplate.send(KafkaTopics.ALERTS_DLT, alert != null ? alert.deviceId() : null, alert);
        Counter.builder("kafka_consume_errors")
                .tag("service", "notification-service")
                .register(meterRegistry)
                .increment();
    }

    private void countNotification(String status, String channel) {
        Counter.builder("notifications_sent")
                .tag("status", status)
                .tag("channel", channel)
                .register(meterRegistry)
                .increment();
    }

    private String channelName(NotificationChannel channel) {
        String className = channel.getClass().getName();
        if (className.contains("EmailNotificationChannel")) {
            return "email";
        }
        if (className.contains("WebhookNotificationChannel")) {
            return "webhook";
        }
        return channel.getClass().getSimpleName();
    }
}
