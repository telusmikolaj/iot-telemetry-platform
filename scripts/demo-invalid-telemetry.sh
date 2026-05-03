#!/usr/bin/env bash
set -euo pipefail

TOPIC="${TOPIC:-raw-telemetry}"
KAFKA_CONTAINER="${KAFKA_CONTAINER:-kafka}"

ts="$(date -u +"%Y-%m-%dT%H:%M:%SZ")"

echo "Sending invalid telemetry event to ${TOPIC}; ingest should route it to ${TOPIC}-dlt"
printf 'invalid-demo|{"deviceId":"","metricType":"temperature","value":22.0,"timestamp":"%s","unit":"C"}\n' "$ts" \
  | docker exec -i "$KAFKA_CONTAINER" kafka-console-producer \
    --bootstrap-server localhost:9092 \
    --topic "$TOPIC" \
    --property parse.key=true \
    --property key.separator='|'

echo "Done. Watch kafka_consume_errors_total{service=\"ingest-service\"}."
