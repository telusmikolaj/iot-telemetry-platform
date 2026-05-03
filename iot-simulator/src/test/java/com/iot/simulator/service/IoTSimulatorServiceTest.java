package com.iot.simulator.service;

import com.iot.common.config.KafkaTopics;
import com.iot.common.event.TelemetryEvent;
import com.iot.simulator.device.DeviceRegistry;
import com.iot.simulator.device.VirtualDevice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IoTSimulatorServiceTest {

    @Mock
    private DeviceRegistry deviceRegistry;

    @Mock
    private KafkaTemplate<String, TelemetryEvent> kafkaTemplate;

    @Captor
    private ArgumentCaptor<TelemetryEvent> eventCaptor;

    private IoTSimulatorService service;

    @BeforeEach
    void setUp() {
        service = new IoTSimulatorService(deviceRegistry, kafkaTemplate);
    }

    @Test
    void generateAndSend_shouldSendEventForEachDevice() {
        VirtualDevice device1 = new VirtualDevice("temp-001", "temperature", "°C", 22.0, 5.0, 0.5, 0.0, 3.0);
        VirtualDevice device2 = new VirtualDevice("hum-001", "humidity", "%", 55.0, 10.0, 2.0, 0.0, 3.0);

        when(deviceRegistry.getDevices()).thenReturn(List.of(device1, device2));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(new CompletableFuture<>());

        service.generateAndSend();

        verify(kafkaTemplate, times(2)).send(
                eq(KafkaTopics.RAW_TELEMETRY),
                any(String.class),
                eventCaptor.capture()
        );

        List<TelemetryEvent> sentEvents = eventCaptor.getAllValues();
        assertThat(sentEvents).hasSize(2);
        assertThat(sentEvents).extracting(TelemetryEvent::deviceId)
                .containsExactlyInAnyOrder("temp-001", "hum-001");
    }
}