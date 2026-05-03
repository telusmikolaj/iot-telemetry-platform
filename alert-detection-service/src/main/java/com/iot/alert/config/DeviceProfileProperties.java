package com.iot.alert.config;

import com.iot.common.model.DeviceProfile;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Data
@Component
@ConfigurationProperties(prefix = "alert")
public class DeviceProfileProperties {

    private List<DeviceProfile> profiles;

    private Map<String, DeviceProfile> profilesByMetricType;

    public Optional<DeviceProfile> findByMetricType(String metricType) {
        if (profilesByMetricType == null && profiles != null) {
            profilesByMetricType = profiles.stream()
                    .collect(Collectors.toMap(DeviceProfile::getMetricType, Function.identity()));
        }
        return Optional.ofNullable(
                profilesByMetricType != null ? profilesByMetricType.get(metricType) : null
        );
    }
}