package com.iot.notification.consumer;

import com.iot.common.event.Alert;
import com.iot.common.model.AlertSeverity;
import com.iot.notification.channel.NotificationChannel;
import com.iot.notification.service.NotificationDedupService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.kafka.core.KafkaTemplate;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

    @Test
    void consume_shouldRouteAlertToSupportingChannels() {
        NotificationChannel emailChannel = mock(NotificationChannel.class);
        NotificationChannel webhookChannel = mock(NotificationChannel.class);
        NotificationDedupService dedupService = mock(NotificationDedupService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        when(emailChannel.supports(AlertSeverity.CRITICAL)).thenReturn(true);
        when(webhookChannel.supports(AlertSeverity.CRITICAL)).thenReturn(true);
        when(dedupService.shouldProcess(any())).thenReturn(true);

        NotificationConsumer consumer = new NotificationConsumer(
                List.of(emailChannel, webhookChannel), dedupService, dltTemplate, meterRegistry
        );

        Alert alert = new Alert("temp-001", AlertSeverity.CRITICAL,
                "Temperature too high", Instant.now(), "temperature", 50.0);

        consumer.consume(alert);

        verify(emailChannel).send(alert);
        verify(webhookChannel).send(alert);
    }

    @Test
    void consume_shouldSkipUnsupportedChannels() {
        NotificationChannel emailChannel = mock(NotificationChannel.class);
        NotificationChannel webhookChannel = mock(NotificationChannel.class);
        NotificationDedupService dedupService = mock(NotificationDedupService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        when(emailChannel.supports(AlertSeverity.INFO)).thenReturn(false);
        when(webhookChannel.supports(AlertSeverity.INFO)).thenReturn(true);
        when(dedupService.shouldProcess(any())).thenReturn(true);

        NotificationConsumer consumer = new NotificationConsumer(
                List.of(emailChannel, webhookChannel), dedupService, dltTemplate, meterRegistry
        );

        Alert alert = new Alert("temp-001", AlertSeverity.INFO,
                "Minor fluctuation", Instant.now(), "temperature", 23.0);

        consumer.consume(alert);

        verify(emailChannel, never()).send(any());
        verify(webhookChannel).send(alert);
    }

    @Test
    void consume_shouldContinueIfChannelFails() {
        NotificationChannel failingChannel = mock(NotificationChannel.class);
        NotificationChannel workingChannel = mock(NotificationChannel.class);
        NotificationDedupService dedupService = mock(NotificationDedupService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        when(failingChannel.supports(AlertSeverity.WARNING)).thenReturn(true);
        when(workingChannel.supports(AlertSeverity.WARNING)).thenReturn(true);
        doThrow(new RuntimeException("SMTP down")).when(failingChannel).send(any());
        when(dedupService.shouldProcess(any())).thenReturn(true);

        NotificationConsumer consumer = new NotificationConsumer(
                List.of(failingChannel, workingChannel), dedupService, dltTemplate, meterRegistry
        );

        Alert alert = new Alert("temp-001", AlertSeverity.WARNING,
                "Temperature rising", Instant.now(), "temperature", 36.0);

        consumer.consume(alert);

        verify(workingChannel).send(alert);
    }

    @Test
    void consume_shouldSkipDuplicateAlert() {
        NotificationChannel channel = mock(NotificationChannel.class);
        NotificationDedupService dedupService = mock(NotificationDedupService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        when(dedupService.shouldProcess(any())).thenReturn(false);

        NotificationConsumer consumer = new NotificationConsumer(
                List.of(channel), dedupService, dltTemplate, meterRegistry
        );

        Alert alert = new Alert("temp-001", AlertSeverity.WARNING,
                "Temperature rising", Instant.now(), "temperature", 36.0);

        consumer.consume(alert);

        verify(channel, never()).send(any());
    }
}
