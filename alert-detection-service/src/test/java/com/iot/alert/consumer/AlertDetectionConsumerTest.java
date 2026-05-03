package com.iot.alert.consumer;

import com.iot.alert.service.AlertGeneratorService;
import com.iot.common.event.TelemetryEvent;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AlertDetectionConsumerTest {

    @Test
    void consume_shouldRouteInvalidPayloadToDlt() {
        AlertGeneratorService generatorService = mock(AlertGeneratorService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        AlertDetectionConsumer consumer = new AlertDetectionConsumer(generatorService, dltTemplate, meterRegistry);

        TelemetryEvent invalid = new TelemetryEvent("", "temperature", 20.0, Instant.now(), "C");
        consumer.consume(invalid);

        verify(dltTemplate).send(any(), any(), any());
        verifyNoInteractions(generatorService);
    }

    @Test
    void consume_shouldProcessValidPayload() {
        AlertGeneratorService generatorService = mock(AlertGeneratorService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        AlertDetectionConsumer consumer = new AlertDetectionConsumer(generatorService, dltTemplate, meterRegistry);

        TelemetryEvent valid = new TelemetryEvent("temp-001", "temperature", 20.0, Instant.now(), "C");
        consumer.consume(valid);

        verify(generatorService).process(valid);
        verifyNoInteractions(dltTemplate);
    }
}
