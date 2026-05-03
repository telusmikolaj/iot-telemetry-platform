package com.iot.alert.service;

import com.iot.alert.config.DeviceProfileProperties;
import com.iot.alert.detection.AnomalyDetector;
import com.iot.alert.entity.AlertEntity;
import com.iot.alert.repository.AlertRepository;
import com.iot.common.config.KafkaTopics;
import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.AlertSeverity;
import com.iot.common.model.DeviceProfile;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertGeneratorServiceTest {

    @Mock
    private AnomalyDetector anomalyDetector;

    @Mock
    private DeviceProfileProperties profileProperties;

    @Mock
    private KafkaTemplate<String, Alert> kafkaTemplate;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertDedupService alertDedupService;

    @Mock
    private ActiveAlertStateService activeAlertStateService;

    private SimpleMeterRegistry meterRegistry;
    private AlertGeneratorService service;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new AlertGeneratorService(
                anomalyDetector,
                profileProperties,
                kafkaTemplate,
                alertRepository,
                alertDedupService,
                activeAlertStateService,
                meterRegistry
        );
    }

    @Test
    void process_multipleStrategyAlerts_shouldPublishSingleHighestSeverityAlertWithReason() {
        TelemetryEvent event = event();
        DeviceProfile profile = profile();

        Alert thresholdAlert = new Alert(
                event.deviceId(),
                AlertSeverity.INFO,
                "Threshold violation: temperature=38.20C",
                event.timestamp(),
                event.metricType(),
                event.value()
        );
        Alert movingAverageAlert = new Alert(
                event.deviceId(),
                AlertSeverity.CRITICAL,
                "Moving average anomaly: z-score=5.70",
                event.timestamp(),
                event.metricType(),
                event.value()
        );

        when(profileProperties.findByMetricType(event.metricType())).thenReturn(Optional.of(profile));
        when(anomalyDetector.analyze(event, profile)).thenReturn(List.of(thresholdAlert, movingAverageAlert));
        when(alertDedupService.shouldProcess(any(Alert.class))).thenReturn(true);

        service.process(event);

        ArgumentCaptor<AlertEntity> entityCaptor = ArgumentCaptor.forClass(AlertEntity.class);
        verify(alertRepository).save(entityCaptor.capture());
        AlertEntity persisted = entityCaptor.getValue();
        assertThat(persisted.getSeverity()).isEqualTo(AlertSeverity.CRITICAL.name());
        assertThat(persisted.getMessage()).contains("Combined detection (2 signals). Reason:");
        assertThat(persisted.getMessage()).contains("Threshold violation");
        assertThat(persisted.getMessage()).contains("Moving average anomaly");

        ArgumentCaptor<Alert> alertCaptor = ArgumentCaptor.forClass(Alert.class);
        verify(kafkaTemplate).send(eq(KafkaTopics.ALERTS), eq(event.deviceId()), alertCaptor.capture());
        Alert published = alertCaptor.getValue();
        assertThat(published.severity()).isEqualTo(AlertSeverity.CRITICAL);
        assertThat(published.message()).contains("Reason:");

        verify(activeAlertStateService).markActive(any(Alert.class));
        verify(activeAlertStateService, never()).markRecovered(event);
        assertThat(meterRegistry.get("alerts_generated")
                .tag("severity", "CRITICAL")
                .tag("metric", "temperature")
                .counter()
                .count()).isEqualTo(1.0);
    }

    @Test
    void process_noAlerts_shouldMarkRecovered() {
        TelemetryEvent event = event();
        DeviceProfile profile = profile();

        when(profileProperties.findByMetricType(event.metricType())).thenReturn(Optional.of(profile));
        when(anomalyDetector.analyze(event, profile)).thenReturn(List.of());

        service.process(event);

        verify(activeAlertStateService).markRecovered(event);
        verifyNoInteractions(alertDedupService);
        verifyNoInteractions(alertRepository);
        verifyNoInteractions(kafkaTemplate);
    }

    @Test
    void process_dedupRejected_shouldNotPersistOrPublish() {
        TelemetryEvent event = event();
        DeviceProfile profile = profile();
        Alert singleAlert = new Alert(
                event.deviceId(),
                AlertSeverity.WARNING,
                "Threshold violation: temperature=36.20C",
                event.timestamp(),
                event.metricType(),
                event.value()
        );

        when(profileProperties.findByMetricType(event.metricType())).thenReturn(Optional.of(profile));
        when(anomalyDetector.analyze(event, profile)).thenReturn(List.of(singleAlert));
        when(alertDedupService.shouldProcess(any(Alert.class))).thenReturn(false);

        service.process(event);

        verify(activeAlertStateService).markActive(any(Alert.class));
        verify(alertRepository, never()).save(any(AlertEntity.class));
        verify(kafkaTemplate, never()).send(any(), any(), any());
        assertThat(meterRegistry.find("alerts_generated").counters()).isEmpty();
    }

    private TelemetryEvent event() {
        return new TelemetryEvent(
                "temp-sensor-009",
                "temperature",
                36.2,
                Instant.parse("2026-02-16T22:14:09Z"),
                "C"
        );
    }

    private DeviceProfile profile() {
        return DeviceProfile.builder()
                .deviceId("temp-sensor-009")
                .metricType("temperature")
                .minThreshold(10.0)
                .maxThreshold(35.0)
                .deviationThreshold(2.5)
                .build();
    }
}
