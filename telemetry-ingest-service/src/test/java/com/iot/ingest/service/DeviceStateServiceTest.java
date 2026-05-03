package com.iot.ingest.service;

import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.DeviceState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceStateServiceTest {

    @Mock
    private RedisTemplate<String, DeviceState> redisTemplate;

    @Mock
    private ValueOperations<String, DeviceState> valueOperations;

    private DeviceStateService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new DeviceStateService(redisTemplate);
    }

    @Test
    void updateState_shouldStoreDeviceStateInRedis() {
        TelemetryEvent event = new TelemetryEvent(
                "temp-001", "temperature", 22.5, Instant.now(), "°C"
        );

        service.updateState(event);

        ArgumentCaptor<DeviceState> captor = ArgumentCaptor.forClass(DeviceState.class);
        verify(valueOperations).set(
                eq("device:state:temp-001"),
                captor.capture(),
                any(Duration.class)
        );

        DeviceState stored = captor.getValue();
        assertThat(stored.getDeviceId()).isEqualTo("temp-001");
        assertThat(stored.getMetricType()).isEqualTo("temperature");
        assertThat(stored.getLastReading()).isEqualTo(22.5);
        assertThat(stored.getStatus()).isEqualTo(DeviceState.DeviceStatus.ONLINE);
    }

    @Test
    void getState_shouldReturnDeviceStateFromRedis() {
        DeviceState state = DeviceState.builder()
                .deviceId("temp-001")
                .status(DeviceState.DeviceStatus.ONLINE)
                .build();
        when(valueOperations.get("device:state:temp-001")).thenReturn(state);

        var result = service.getState("temp-001");

        assertThat(result).isPresent();
        assertThat(result.get().getDeviceId()).isEqualTo("temp-001");
    }

    @Test
    void getState_shouldReturnEmptyForUnknownDevice() {
        when(valueOperations.get("device:state:unknown")).thenReturn(null);

        var result = service.getState("unknown");

        assertThat(result).isEmpty();
    }
}