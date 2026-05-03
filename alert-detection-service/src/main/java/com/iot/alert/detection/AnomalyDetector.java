package com.iot.alert.detection;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.DeviceProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AnomalyDetector {

    private final List<AnomalyDetectionStrategy> strategies;

    public List<Alert> analyze(TelemetryEvent event, DeviceProfile profile) {
        return strategies.stream()
                .map(strategy -> strategy.detect(event, profile))
                .flatMap(Optional::stream)
                .toList();
    }
}