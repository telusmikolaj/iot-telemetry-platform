package com.iot.alert.detection;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.AlertSeverity;
import com.iot.common.model.DeviceProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ThresholdStrategyTest {

    private ThresholdStrategy strategy;
    private DeviceProfile profile;

    @BeforeEach
    void setUp() {
        strategy = new ThresholdStrategy();
        profile = DeviceProfile.builder()
                .deviceId("temp-001")
                .metricType("temperature")
                .minThreshold(10.0)
                .maxThreshold(35.0)
                .deviationThreshold(2.5)
                .build();
    }

    @Test
    void detect_normalValue_shouldReturnEmpty() {
        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 22.0, Instant.now(), "°C");

        Optional<Alert> result = strategy.detect(event, profile);

        assertThat(result).isEmpty();
    }

    @Test
    void detect_valueAboveMax_shouldReturnAlert() {
        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 40.0, Instant.now(), "°C");

        Optional<Alert> result = strategy.detect(event, profile);

        assertThat(result).isPresent();
        assertThat(result.get().deviceId()).isEqualTo("temp-001");
        assertThat(result.get().severity()).isIn(AlertSeverity.INFO, AlertSeverity.WARNING);
        assertThat(result.get().message()).contains("°C");
    }

    @Test
    void detect_valueFarAboveMax_shouldReturnCritical() {
        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 55.0, Instant.now(), "°C");

        Optional<Alert> result = strategy.detect(event, profile);

        assertThat(result).isPresent();
        assertThat(result.get().severity()).isEqualTo(AlertSeverity.CRITICAL);
    }

    @Test
    void detect_valueBelowMin_shouldReturnAlert() {
        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 5.0, Instant.now(), "°C");

        Optional<Alert> result = strategy.detect(event, profile);

        assertThat(result).isPresent();
    }

    @Test
    void detect_valueOnBoundary_shouldReturnEmpty() {
        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 35.0, Instant.now(), "°C");

        Optional<Alert> result = strategy.detect(event, profile);

        assertThat(result).isEmpty();
    }
}
