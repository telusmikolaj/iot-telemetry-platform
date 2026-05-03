#!/usr/bin/env bash
set -euo pipefail

TOPIC="${TOPIC:-raw-telemetry}"
KAFKA_CONTAINER="${KAFKA_CONTAINER:-kafka}"
DEVICE_ID="${DEVICE_ID:-temp-demo-001}"
METRIC_TYPE="${METRIC_TYPE:-temperature}"
VALUE="${VALUE:-42.5}"
UNIT="${UNIT:-C}"
COUNT="${COUNT:-5}"

timestamp() {
  date -u +"%Y-%m-%dT%H:%M:%SZ"
}

echo "Sending ${COUNT} anomalous telemetry events to ${TOPIC} via ${KAFKA_CONTAINER}"
for _ in $(seq 1 "$COUNT"); do
  ts="$(timestamp)"
  printf '%s|{"deviceId":"%s","metricType":"%s","value":%s,"timestamp":"%s","unit":"%s"}\n' \
    "$DEVICE_ID" "$DEVICE_ID" "$METRIC_TYPE" "$VALUE" "$ts" "$UNIT"
done | docker exec -i "$KAFKA_CONTAINER" kafka-console-producer \
  --bootstrap-server localhost:9092 \
  --topic "$TOPIC" \
  --property parse.key=true \
  --property key.separator='|'

echo "Done. Watch alerts_generated_total and the Recent Alerts panel."
