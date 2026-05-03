package com.iot.notification.service;

import com.iot.common.event.Alert;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class NotificationDedupService {

    private static final String DEDUP_KEY_PREFIX = "notification:dedup:";

    private final StringRedisTemplate redisTemplate;

    @Value("${notification.dedup-window-seconds:60}")
    private long dedupWindowSeconds;

    public boolean shouldProcess(Alert alert) {
        String fingerprint = alert.deviceId() + ":" + alert.metricType() + ":" + alert.severity();
        String key = DEDUP_KEY_PREFIX + fingerprint;
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(key, "1", Duration.ofSeconds(Math.max(dedupWindowSeconds, 1)));
        return Boolean.TRUE.equals(acquired);
    }
}
