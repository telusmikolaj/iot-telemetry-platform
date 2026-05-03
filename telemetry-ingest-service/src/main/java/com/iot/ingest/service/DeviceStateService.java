package com.iot.ingest.service;

import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.DeviceState;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DeviceStateService {

    private static final Logger log = LoggerFactory.getLogger(DeviceStateService.class);
    private static final String DEVICE_STATE_PREFIX = "device:state:";
    private static final Duration STATE_TTL = Duration.ofMinutes(10);

    private final RedisTemplate<String, DeviceState> redisTemplate;

    public void updateState(TelemetryEvent event) {
        String key = DEVICE_STATE_PREFIX + event.deviceId();
        DeviceState state = DeviceState.builder()
                .deviceId(event.deviceId())
                .metricType(event.metricType())
                .lastReading(event.value())
                .lastSeen(event.timestamp())
                .status(DeviceState.DeviceStatus.ONLINE)
                .build();
        redisTemplate.opsForValue().set(key, state, STATE_TTL);
        log.trace("Updated state for device {}", event.deviceId());
    }

    public Optional<DeviceState> getState(String deviceId) {
        String key = DEVICE_STATE_PREFIX + deviceId;
        return Optional.ofNullable(redisTemplate.opsForValue().get(key));
    }
}