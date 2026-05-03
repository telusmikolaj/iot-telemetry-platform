package com.iot.common.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceProfile implements Serializable {

    private String deviceId;
    private String metricType;
    private double minThreshold;
    private double maxThreshold;
    private double deviationThreshold;
}