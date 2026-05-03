package com.iot.alert.detection;

import com.iot.common.event.Alert;
import com.iot.common.event.TelemetryEvent;
import com.iot.common.model.DeviceProfile;

import java.util.Optional;

public interface AnomalyDetectionStrategy {

    Optional<Alert> detect(TelemetryEvent event, DeviceProfile profile);
}