package com.iot.ingest.consumer;

import com.iot.common.event.TelemetryEvent;
import com.iot.ingest.service.DeviceStateService;
import com.iot.ingest.service.TelemetryPersistenceService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TelemetryIngestConsumerTest {

    @Test
    void consume_shouldRouteInvalidEventToDlt() {
        TelemetryPersistenceService persistenceService = mock(TelemetryPersistenceService.class);
        DeviceStateService stateService = mock(DeviceStateService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        TelemetryIngestConsumer consumer = new TelemetryIngestConsumer(
                persistenceService, stateService, dltTemplate, meterRegistry
        );

        TelemetryEvent invalid = new TelemetryEvent("", "temperature", 10.0, Instant.now(), "C");

        consumer.consume(List.of(invalid));

        verify(dltTemplate).send(any(), any(), any());
        verifyNoInteractions(persistenceService);
    }

    @Test
    void consume_shouldPersistValidEvents() {
        TelemetryPersistenceService persistenceService = mock(TelemetryPersistenceService.class);
        DeviceStateService stateService = mock(DeviceStateService.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> dltTemplate = mock(KafkaTemplate.class);
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

        TelemetryIngestConsumer consumer = new TelemetryIngestConsumer(
                persistenceService, stateService, dltTemplate, meterRegistry
        );

        TelemetryEvent valid = new TelemetryEvent("temp-001", "temperature", 22.0, Instant.now(), "C");

        consumer.consume(List.of(valid));

        verify(persistenceService).saveBatch(List.of(valid));
        verify(stateService).updateState(valid);
        verifyNoInteractions(dltTemplate);
    }
}
