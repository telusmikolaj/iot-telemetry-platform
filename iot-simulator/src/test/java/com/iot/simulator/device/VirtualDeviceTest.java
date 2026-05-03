package com.iot.simulator.device;

import com.iot.common.event.TelemetryEvent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class VirtualDeviceTest {

    @Test
    void generateReading_shouldReturnValidEvent() {
        VirtualDevice device = new VirtualDevice(
                "temp-001", "temperature", "°C",
                22.0, 5.0, 0.5, 0.0, 3.0
        );

        TelemetryEvent event = device.generateReading();

        assertThat(event.deviceId()).isEqualTo("temp-001");
        assertThat(event.metricType()).isEqualTo("temperature");
        assertThat(event.unit()).isEqualTo("°C");
        assertThat(event.timestamp()).isNotNull();
    }

    @Test
    void generateReading_shouldProduceValuesNearBaseValue() {
        VirtualDevice device = new VirtualDevice(
                "temp-001", "temperature", "°C",
                22.0, 5.0, 0.5, 0.0, 3.0
        );

        List<Double> values = IntStream.range(0, 1000)
                .mapToObj(i -> device.generateReading().value())
                .toList();

        double avg = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        assertThat(avg).isBetween(15.0, 30.0);
    }

    @Test
    void generateReading_withHighAnomalyProbability_shouldProduceOutliers() {
        VirtualDevice device = new VirtualDevice(
                "temp-001", "temperature", "°C",
                22.0, 5.0, 0.5, 1.0, 3.0
        );

        List<Double> values = IntStream.range(0, 100)
                .mapToObj(i -> device.generateReading().value())
                .toList();

        double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0);

        // With 100% anomaly probability and multiplier=3, range should exceed normal amplitude
        assertThat(max - min).isGreaterThan(10.0);
    }
}