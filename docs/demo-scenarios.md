# Demo scenarios

These scenarios are designed for a 10-15 minute defense demo. Start from a clean local stack:

```bash
docker compose -f docker-compose.app.yml up -d --build
./scripts/smoke-check.sh docker-compose.app.yml
./scripts/verify-observability.sh
```

Open:

- Grafana: <http://localhost:3000>
- Prometheus: <http://localhost:9090>
- MailHog: <http://localhost:8025>

## 1. Normal operation

Goal: show stable telemetry ingestion and readable device state.

1. Keep the simulator running for 2-3 minutes.
2. Open the `IoT Telemetry Platform` dashboard.
3. Point out telemetry trends, ingestion throughput, recent alerts and device health.
4. Open the `IoT Observability` dashboard.
5. Confirm Prometheus target health is UP for compose services.

Useful checks:

```bash
./scripts/verify-observability.sh
```

## 2. Anomaly spike

Goal: show that a suspicious value becomes one alert with an explicit reason.

```bash
./scripts/demo-anomaly.sh
```

Expected result:

- `Recent Alerts` shows a new temperature alert.
- The alert message starts with `Reason:` or `Combined detection`.
- `alerts_generated_total` increases in Prometheus/Grafana.
- `notifications_sent_total` increases if a configured channel supports the severity.

Prometheus query:

```promql
sum by (severity, metric) (increase(alerts_generated_total[5m]))
```

## 3. Bad event and DLQ path

Goal: show that malformed telemetry does not crash the consumer and is visible in observability.

```bash
./scripts/demo-invalid-telemetry.sh
```

Expected result:

- `kafka_consume_errors_total{service="ingest-service"}` increases.
- The invalid message is routed to `raw-telemetry-dlt`.
- The ingest service remains healthy.

Optional Kafka check:

```bash
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic raw-telemetry-dlt \
  --from-beginning \
  --max-messages 1
```

## 4. Notification channel failure

Goal: show channel-level failure telemetry without stopping the pipeline.

```bash
./scripts/demo-notification-failure.sh
```

Expected result:

- `notifications_sent_total{status="failure"}` increases.
- Alert generation and ingestion continue.
- The failed infrastructure can be restored with:

```bash
docker compose -f docker-compose.app.yml start mailhog
```

Prometheus query:

```promql
sum by (channel, status) (increase(notifications_sent_total[5m]))
```
