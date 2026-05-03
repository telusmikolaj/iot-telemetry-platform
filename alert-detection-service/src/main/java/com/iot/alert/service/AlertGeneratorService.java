package com.iot.alert.service;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.alert.config.DeviceProfileProperties;
import com.iot.alert.detection.AnomalyDetector;
import com.iot.alert.entity.AlertEntity;
import com.iot.alert.repository.AlertRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Comparator;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlertGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(AlertGeneratorService.class);

    private final AnomalyDetector anomalyDetector;
    private final DeviceProfileProperties profileProperties;
    private final KafkaTemplate<String, Alert> kafkaTemplate;
    private final AlertRepository alertRepository;
    private final AlertDedupService alertDedupService;
    private final ActiveAlertStateService activeAlertStateService;
    private final MeterRegistry meterRegistry;

    public void process(TelemetryEvent event) {
        profileProperties.findByMetricType(event.metricType()).ifPresent(profile -> {
            List<Alert> strategyAlerts = anomalyDetector.analyze(event, profile);
            if (strategyAlerts.isEmpty()) {
                activeAlertStateService.markRecovered(event);
                return;
            }

            Alert mergedAlert = mergeAlerts(event, strategyAlerts);
            activeAlertStateService.markActive(mergedAlert);

            if (!alertDedupService.shouldProcess(mergedAlert)) {
                log.debug("Skipping duplicate alert for {} {}", mergedAlert.deviceId(), mergedAlert.metricType());
                return;
            }

            persistAlert(mergedAlert);
            kafkaTemplate.send(KafkaTopics.ALERTS, mergedAlert.deviceId(), mergedAlert);
            Counter.builder("alerts_generated")
                    .tag("severity", mergedAlert.severity().name())
                    .tag("metric", mergedAlert.metricType())
                    .register(meterRegistry)
                    .increment();
            log.warn("Alert generated: [{}] {} - {}", mergedAlert.severity(), mergedAlert.deviceId(), mergedAlert.message());
        });
    }

    private Alert mergeAlerts(TelemetryEvent event, List<Alert> alerts) {
        Alert highestSeverityAlert = alerts.stream()
                .max(Comparator.comparingInt(alert -> alert.severity().ordinal()))
                .orElseThrow();

        String reason = alerts.stream()
                .map(Alert::message)
                .distinct()
                .collect(Collectors.joining(" | "));

        String message = alerts.size() == 1
                ? "Reason: " + reason
                : "Combined detection (" + alerts.size() + " signals). Reason: " + reason;

        return new Alert(
                event.deviceId(),
                highestSeverityAlert.severity(),
                message,
                event.timestamp(),
                event.metricType(),
                event.value()
        );
    }

    private void persistAlert(Alert alert) {
        AlertEntity entity = AlertEntity.builder()
                .deviceId(alert.deviceId())
                .severity(alert.severity().name())
                .message(alert.message())
                .metricType(alert.metricType())
                .value(alert.value())
                .timestamp(alert.timestamp())
                .build();
        alertRepository.save(entity);
    }
}
