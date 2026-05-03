package com.iot.simulator.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "simulator")
public class SimulatorProperties {

    private long intervalMs = 5000;
    private double anomalyProbability = 0.05;
    private double anomalyMultiplier = 3.0;
    private List<DeviceTemplate> devices;

    @Data
    public static class DeviceTemplate {
        private String prefix;
        private String metricType;
        private String unit;
        private int count;
        private double baseValue;
        private double amplitude;
        private double noiseStdDev;
    }
}
