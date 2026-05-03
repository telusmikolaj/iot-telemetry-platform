#!/usr/bin/env bash
set -euo pipefail

PROMETHEUS_URL="${PROMETHEUS_URL:-http://localhost:9090}"

require() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "Missing required command: $1" >&2
    exit 1
  fi
}

query() {
  local expr="$1"
  curl -fsSG "${PROMETHEUS_URL}/api/v1/query" --data-urlencode "query=${expr}"
}

print_series_count() {
  local label="$1"
  local expr="$2"
  local count
  count="$(query "$expr" | jq '.data.result | length')"
  printf "%-42s %s\n" "$label" "$count"
}

require curl
require jq

echo "==> Checking Prometheus readiness at ${PROMETHEUS_URL}"
curl -fsS "${PROMETHEUS_URL}/-/ready" >/dev/null

echo "==> Scrape targets"
query 'up{job=~"iot-services-(compose|host)"}' \
  | jq -r '.data.result[] | "\(.metric.runtime // "-")/\(.metric.service // .metric.instance): \(.value[1])"'

compose_up="$(query 'sum(up{job="iot-services-compose"})' | jq -r '.data.result[0].value[1] // "0"')"
host_up="$(query 'sum(up{job="iot-services-host"})' | jq -r '.data.result[0].value[1] // "0"')"

if [ "${compose_up%.*}" = "0" ] && [ "${host_up%.*}" = "0" ]; then
  echo "No application scrape target is UP. Check Prometheus datasource and service ports." >&2
  exit 1
fi

echo "==> Business metric series currently visible for Docker Compose dashboard"
print_series_count "telemetry_ingested_total" 'telemetry_ingested_total{runtime="compose"}'
print_series_count "alerts_generated_total" 'alerts_generated_total{runtime="compose"}'
print_series_count "notifications_sent_total" 'notifications_sent_total{runtime="compose"}'
print_series_count "kafka_consume_errors_total" 'kafka_consume_errors_total{runtime="compose"}'

echo "==> JVM/HTTP metric sanity"
print_series_count "jvm_memory_used_bytes" 'jvm_memory_used_bytes{area="heap",job="iot-services-compose"}'
print_series_count "http_server_requests_seconds_count" 'http_server_requests_seconds_count{job="iot-services-compose"}'

echo "Observability check finished."
echo "Counters with 0 series usually mean the event has not happened yet; use scripts/demo-anomaly.sh or scripts/demo-invalid-telemetry.sh."
