package com.iot.notification.channel;

import com.iot.common.event.Alert;
import com.iot.common.model.AlertSeverity;

public interface NotificationChannel {

    boolean supports(AlertSeverity severity);

    void send(Alert alert);
}