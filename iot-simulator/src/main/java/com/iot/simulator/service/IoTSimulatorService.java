package com.iot.simulator.service;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.TelemetryEvent;
import com.iot.simulator.device.DeviceRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IoTSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(IoTSimulatorService.class);

    private final DeviceRegistry deviceRegistry;
    private final KafkaTemplate<String, TelemetryEvent> kafkaTemplate;

    @Scheduled(fixedRateString = "${simulator.interval-ms:5000}")
    public void generateAndSend() {
        List<TelemetryEvent> events = deviceRegistry.getDevices()
                .parallelStream()
                .map(device -> device.generateReading())
                .toList();

        events.forEach(event ->
                kafkaTemplate.send(KafkaTopics.RAW_TELEMETRY, event.deviceId(), event)
        );

        log.info("Sent {} telemetry events to '{}'", events.size(), KafkaTopics.RAW_TELEMETRY);
    }
}