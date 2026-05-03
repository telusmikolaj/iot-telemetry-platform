package com.iot.common.config;

public final class KafkaTopics {

    private KafkaTopics() {
    }

    public static final String RAW_TELEMETRY = "raw-telemetry";
    public static final String RAW_TELEMETRY_DLT = "raw-telemetry-dlt";
    public static final String ALERTS = "alerts";
    public static final String ALERTS_DLT = "alerts-dlt";
}
