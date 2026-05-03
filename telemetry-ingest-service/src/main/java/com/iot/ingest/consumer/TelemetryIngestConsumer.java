package com.iot.ingest.consumer;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.TelemetryEvent;
import com.iot.ingest.service.DeviceStateService;
import com.iot.ingest.service.TelemetryPersistenceService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TelemetryIngestConsumer {

    private static final Logger log = LoggerFactory.getLogger(TelemetryIngestConsumer.class);

    private final TelemetryPersistenceService persistenceService;
    private final DeviceStateService deviceStateService;
    private final KafkaTemplate<String, Object> dltKafkaTemplate;
    private final MeterRegistry meterRegistry;

    @KafkaListener(topics = KafkaTopics.RAW_TELEMETRY, groupId = "ingest-service")
    public void consume(List<TelemetryEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }
        log.info("Received batch of {} telemetry events", events.size());

        List<TelemetryEvent> validEvents = new ArrayList<>(events.size());
        for (TelemetryEvent event : events) {
            if (isValid(event)) {
                validEvents.add(event);
                continue;
            }
            routeToDlt(event, "Invalid telemetry payload");
        }

        if (validEvents.isEmpty()) {
            return;
        }

        persistenceService.saveBatch(validEvents);
        validEvents.forEach(deviceStateService::updateState);
        Counter.builder("telemetry_ingested")
                .register(meterRegistry)
                .increment(validEvents.size());
    }

    private boolean isValid(TelemetryEvent event) {
        return event != null
                && StringUtils.hasText(event.deviceId())
                && StringUtils.hasText(event.metricType())
                && event.timestamp() != null
                && !Double.isNaN(event.value())
                && !Double.isInfinite(event.value());
    }

    private void routeToDlt(TelemetryEvent event, String reason) {
        log.warn("Routing invalid telemetry to DLT. reason='{}', event={}", reason, event);
        dltKafkaTemplate.send(KafkaTopics.RAW_TELEMETRY_DLT, event != null ? event.deviceId() : null, event);
        Counter.builder("kafka_consume_errors")
                .tag("service", "ingest-service")
                .register(meterRegistry)
                .increment();
    }
}
