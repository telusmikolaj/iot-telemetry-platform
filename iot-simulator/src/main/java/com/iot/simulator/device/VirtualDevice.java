package com.iot.simulator.device;

import com.iot.common.event.TelemetryEvent;
import lombok.Getter;

import java.time.Instant;
import java.util.Random;

@Getter
public class VirtualDevice {

    private final String deviceId;
    private final String metricType;
    private final String unit;
    private final double baseValue;
    private final double amplitude;
    private final double noiseStdDev;
    private final double anomalyProbability;
    private final double anomalyMultiplier;
    private final Random random;

    private long tickCount = 0;

    public VirtualDevice(String deviceId, String metricType, String unit,
                         double baseValue, double amplitude, double noiseStdDev,
                         double anomalyProbability, double anomalyMultiplier) {
        this.deviceId = deviceId;
        this.metricType = metricType;
        this.unit = unit;
        this.baseValue = baseValue;
        this.amplitude = amplitude;
        this.noiseStdDev = noiseStdDev;
        this.anomalyProbability = anomalyProbability;
        this.anomalyMultiplier = anomalyMultiplier;
        this.random = new Random();
    }

    public TelemetryEvent generateReading() {
        tickCount++;

        double sinComponent = amplitude * Math.sin(2 * Math.PI * tickCount / 360.0);
        double noise = random.nextGaussian() * noiseStdDev;
        double value = baseValue + sinComponent + noise;

        if (random.nextDouble() < anomalyProbability) {
            double direction = random.nextBoolean() ? 1.0 : -1.0;
            value += direction * amplitude * anomalyMultiplier;
        }

        value = Math.round(value * 100.0) / 100.0;

        return new TelemetryEvent(deviceId, metricType, value, Instant.now(), unit);
    }
}
