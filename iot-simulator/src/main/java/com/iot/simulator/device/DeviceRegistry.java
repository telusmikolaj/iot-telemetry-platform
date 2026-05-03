package com.iot.simulator.device;

import com.iot.simulator.config.SimulatorProperties;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DeviceRegistry {

    private static final Logger log = LoggerFactory.getLogger(DeviceRegistry.class);

    private final SimulatorProperties properties;

    @Getter
    private List<VirtualDevice> devices;

    @PostConstruct
    void init() {
        List<VirtualDevice> fleet = new ArrayList<>();
        for (SimulatorProperties.DeviceTemplate template : properties.getDevices()) {
            for (int i = 1; i <= template.getCount(); i++) {
                String deviceId = String.format("%s-%03d", template.getPrefix(), i);
                fleet.add(new VirtualDevice(
                        deviceId,
                        template.getMetricType(),
                        template.getUnit(),
                        template.getBaseValue(),
                        template.getAmplitude(),
                        template.getNoiseStdDev(),
                        properties.getAnomalyProbability(),
                        properties.getAnomalyMultiplier()
                ));
            }
        }
        this.devices = Collections.unmodifiableList(fleet);
        log.info("Initialized {} virtual devices", devices.size());
    }
}
