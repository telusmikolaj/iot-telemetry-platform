package com.iot.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;

public record TelemetryEvent(
        String deviceId,
        String metricType,
        double value,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        Instant timestamp,
        String unit
) {
}