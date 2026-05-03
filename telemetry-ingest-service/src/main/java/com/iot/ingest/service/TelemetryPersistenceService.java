package com.iot.ingest.service;

import com.iot.common.event.TelemetryEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TelemetryPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryPersistenceService.class);

    private static final String INSERT_SQL =
            "INSERT INTO telemetry (device_id, metric_type, value, timestamp, unit) VALUES (?, ?, ?, ?, ?)";

    private final JdbcTemplate jdbcTemplate;

    public void saveBatch(List<TelemetryEvent> events) {
        jdbcTemplate.batchUpdate(INSERT_SQL, events, events.size(),
                (ps, event) -> {
                    ps.setString(1, event.deviceId());
                    ps.setString(2, event.metricType());
                    ps.setDouble(3, event.value());
                    ps.setTimestamp(4, Timestamp.from(event.timestamp()));
                    ps.setString(5, event.unit());
                });
        log.debug("Persisted batch of {} telemetry records", events.size());
    }
}