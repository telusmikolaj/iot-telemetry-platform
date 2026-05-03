package com.iot.alert.service;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActiveAlertStateService {

    private static final String ACTIVE_ALERTS_SET = "alerts:active";

    private final StringRedisTemplate redisTemplate;

    public void markActive(Alert alert) {
        redisTemplate.opsForSet().add(ACTIVE_ALERTS_SET, member(alert.deviceId(), alert.metricType()));
    }

    public void markRecovered(TelemetryEvent event) {
        redisTemplate.opsForSet().remove(ACTIVE_ALERTS_SET, member(event.deviceId(), event.metricType()));
    }

    private String member(String deviceId, String metricType) {
        return deviceId + ":" + metricType;
    }
}
