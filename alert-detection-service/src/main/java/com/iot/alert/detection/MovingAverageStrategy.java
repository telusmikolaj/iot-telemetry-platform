package com.iot.alert.detection;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.AlertSeverity;
import com.iot.common.model.DeviceProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MovingAverageStrategy implements AnomalyDetectionStrategy {

    private static final String READINGS_KEY_PREFIX = "device:readings:";
    private static final int WINDOW_SIZE = 20;

    private final StringRedisTemplate redisTemplate;

    @Override
    public Optional<Alert> detect(TelemetryEvent event, DeviceProfile profile) {
        String key = readingsKey(event.deviceId(), event.metricType());

        List<String> rawValues = redisTemplate.opsForList().range(key, -WINDOW_SIZE, -1);
        if (rawValues == null || rawValues.size() < WINDOW_SIZE / 2) {
            appendCurrentReading(key, event.value());
            return Optional.empty();
        }

        double[] values = rawValues.stream().mapToDouble(Double::parseDouble).toArray();
        double mean = mean(values);
        double stdDev = stdDev(values, mean);

        if (stdDev == 0) {
            appendCurrentReading(key, event.value());
            return Optional.empty();
        }

        double zScore = Math.abs(event.value() - mean) / stdDev;

        if (zScore > profile.getDeviationThreshold()) {
            appendCurrentReading(key, event.value());
            AlertSeverity severity = zScore > profile.getDeviationThreshold() * 2
                    ? AlertSeverity.CRITICAL : AlertSeverity.WARNING;
            String message = String.format(
                    "Moving average anomaly: %s=%.2f, mean=%.2f, z-score=%.2f on device %s",
                    event.metricType(), event.value(), mean, zScore, event.deviceId()
            );
            return Optional.of(new Alert(
                    event.deviceId(), severity, message,
                    event.timestamp(), event.metricType(), event.value()
            ));
        }
        appendCurrentReading(key, event.value());
        return Optional.empty();
    }

    private String readingsKey(String deviceId, String metricType) {
        return READINGS_KEY_PREFIX + deviceId + ":" + metricType;
    }

    private void appendCurrentReading(String key, double value) {
        redisTemplate.opsForList().rightPush(key, String.valueOf(value));
        redisTemplate.opsForList().trim(key, -WINDOW_SIZE, -1);
    }

    private double mean(double[] values) {
        double sum = 0;
        for (double v : values) sum += v;
        return sum / values.length;
    }

    private double stdDev(double[] values, double mean) {
        double sumSq = 0;
        for (double v : values) sumSq += (v - mean) * (v - mean);
        return Math.sqrt(sumSq / values.length);
    }
}
