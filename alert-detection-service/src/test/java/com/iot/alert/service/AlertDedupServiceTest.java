package com.iot.alert.service;

import com.iot.common.event.Alert;
import com.iot.common.model.AlertSeverity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertDedupServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private AlertDedupService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        service = new AlertDedupService(redisTemplate);
        ReflectionTestUtils.setField(service, "dedupWindowSeconds", 60L);
    }

    @Test
    void shouldProcess_firstOccurrenceShouldPass() {
        Alert alert = new Alert("temp-001", AlertSeverity.WARNING, "msg", Instant.now(), "temperature", 36.0);
        when(valueOperations.setIfAbsent(eq("alert:dedup:temp-001:temperature:WARNING"), eq("1"), any()))
                .thenReturn(true);

        boolean result = service.shouldProcess(alert);

        assertThat(result).isTrue();
    }

    @Test
    void shouldProcess_duplicateShouldBeRejected() {
        Alert alert = new Alert("temp-001", AlertSeverity.WARNING, "msg", Instant.now(), "temperature", 36.0);
        when(valueOperations.setIfAbsent(eq("alert:dedup:temp-001:temperature:WARNING"), eq("1"), any()))
                .thenReturn(false);

        boolean result = service.shouldProcess(alert);

        assertThat(result).isFalse();
    }
}
