package com.iot.alert.consumer;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.TelemetryEvent;
import com.iot.alert.service.AlertGeneratorService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AlertDetectionConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertDetectionConsumer.class);

    private final AlertGeneratorService alertGeneratorService;
    private final KafkaTemplate<String, Object> dltKafkaTemplate;
    private final MeterRegistry meterRegistry;

    @KafkaListener(topics = KafkaTopics.RAW_TELEMETRY, groupId = "alert-detection-service")
    public void consume(TelemetryEvent event) {
        if (!isValid(event)) {
            routeToDlt(event, "Invalid telemetry payload");
            return;
        }
        log.debug("Processing event from device: {}", event.deviceId());
        alertGeneratorService.process(event);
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
                .tag("service", "alert-detection-service")
                .register(meterRegistry)
                .increment();
    }
}
