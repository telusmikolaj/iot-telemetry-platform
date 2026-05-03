package com.iot.common.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.iot.common.model.AlertSeverity;

import java.time.Instant;

public record Alert(
        String deviceId,
        AlertSeverity severity,
        String message,
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        Instant timestamp,
        String metricType,
        double value
) {
}