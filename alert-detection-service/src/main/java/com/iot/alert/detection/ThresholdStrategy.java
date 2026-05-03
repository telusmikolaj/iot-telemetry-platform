package com.iot.alert.detection;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.AlertSeverity;
import com.iot.common.model.DeviceProfile;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ThresholdStrategy implements AnomalyDetectionStrategy {

    @Override
    public Optional<Alert> detect(TelemetryEvent event, DeviceProfile profile) {
        double value = event.value();
        double min = profile.getMinThreshold();
        double max = profile.getMaxThreshold();

        if (value < min || value > max) {
            AlertSeverity severity = determineSeverity(value, min, max);
            String unit = event.unit() == null ? "" : event.unit();
            String message = String.format(
                    "Threshold violation: %s=%.2f%s (range: %.2f-%.2f%s) on device %s",
                    event.metricType(), value, unit, min, max, unit, event.deviceId()
            );
            return Optional.of(new Alert(
                    event.deviceId(), severity, message,
                    event.timestamp(), event.metricType(), value
            ));
        }
        return Optional.empty();
    }

    private AlertSeverity determineSeverity(double value, double min, double max) {
        double range = max - min;
        double overshoot = Math.max(value - max, min - value);
        double ratio = overshoot / range;

        if (ratio > 0.5) {
            return AlertSeverity.CRITICAL;
        } else if (ratio > 0.2) {
            return AlertSeverity.WARNING;
        }
        return AlertSeverity.INFO;
    }
}
