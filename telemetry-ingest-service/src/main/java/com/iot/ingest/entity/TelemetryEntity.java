package com.iot.ingest.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "telemetry")
@IdClass(TelemetryEntity.TelemetryId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryEntity {

    @Id
    @Column(nullable = false)
    private Instant timestamp;

    @Id
    @Column(name = "device_id", nullable = false)
    private String deviceId;

    @Column(name = "metric_type", nullable = false)
    private String metricType;

    @Column(nullable = false)
    private double value;

    @Column(nullable = false)
    private String unit;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TelemetryId implements Serializable {
        private Instant timestamp;
        private String deviceId;
    }
}