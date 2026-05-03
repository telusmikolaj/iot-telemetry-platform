package com.iot.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceState implements Serializable {

    private String deviceId;
    private String metricType;
    private double lastReading;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant lastSeen;

    private DeviceStatus status;

    public enum DeviceStatus {
        ONLINE,
        WARNING,
        OFFLINE
    }
}