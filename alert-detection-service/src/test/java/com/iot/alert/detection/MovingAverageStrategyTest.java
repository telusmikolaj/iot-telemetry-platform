package com.iot.alert.detection;

import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.DeviceProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovingAverageStrategyTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ListOperations<String, String> listOperations;

    private MovingAverageStrategy strategy;
    private DeviceProfile profile;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        strategy = new MovingAverageStrategy(redisTemplate);
        profile = DeviceProfile.builder()
                .metricType("temperature")
                .deviationThreshold(2.5)
                .build();
    }

    @Test
    void detect_notEnoughData_shouldReturnEmpty() {
        when(listOperations.rightPush(anyString(), anyString())).thenReturn(1L);
        when(listOperations.range(anyString(), eq(-20L), eq(-1L))).thenReturn(List.of("22.0", "22.5"));

        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 22.0, Instant.now(), "°C");

        assertThat(strategy.detect(event, profile)).isEmpty();
    }

    @Test
    void detect_normalValue_shouldReturnEmpty() {
        List<String> stableReadings = IntStream.range(0, 20)
                .mapToObj(i -> String.valueOf(22.0 + i * 0.1))
                .toList();

        when(listOperations.rightPush(anyString(), anyString())).thenReturn(20L);
        when(listOperations.range(anyString(), eq(-20L), eq(-1L))).thenReturn(stableReadings);

        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 22.5, Instant.now(), "°C");

        assertThat(strategy.detect(event, profile)).isEmpty();
    }

    @Test
    void detect_anomalousValue_shouldReturnAlert() {
        List<String> readingsWithVariation = IntStream.range(0, 20)
                .mapToObj(i -> String.valueOf(22.0 + (i % 2 == 0 ? 0.1 : -0.1)))
                .toList();

        when(listOperations.rightPush(anyString(), anyString())).thenReturn(20L);
        when(listOperations.range(anyString(), eq(-20L), eq(-1L))).thenReturn(readingsWithVariation);

        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 50.0, Instant.now(), "°C");

        assertThat(strategy.detect(event, profile)).isPresent();
    }

    @Test
    void detect_shouldUseMetricScopedRedisKey() {
        when(listOperations.rightPush(anyString(), anyString())).thenReturn(1L);
        when(listOperations.range(anyString(), eq(-20L), eq(-1L))).thenReturn(List.of("22.0", "22.5"));

        TelemetryEvent event = new TelemetryEvent("temp-001", "temperature", 22.0, Instant.now(), "°C");
        strategy.detect(event, profile);

        verify(listOperations).range(eq("device:readings:temp-001:temperature"), eq(-20L), eq(-1L));
        verify(listOperations).rightPush(eq("device:readings:temp-001:temperature"), anyString());
    }
}
