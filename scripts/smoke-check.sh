#!/usr/bin/env bash
set -euo pipefail

COMPOSE_FILE="${1:-docker-compose.app.yml}"

if [[ ! -f "${COMPOSE_FILE}" ]]; then
  echo "Compose file not found: ${COMPOSE_FILE}" >&2
  exit 1
fi

echo "==> Checking running services in ${COMPOSE_FILE}"
SERVICES=()
while IFS= read -r line; do
  [[ -n "${line}" ]] && SERVICES+=("${line}")
done < <(docker compose -f "${COMPOSE_FILE}" config --services)

RUNNING=()
while IFS= read -r line; do
  [[ -n "${line}" ]] && RUNNING+=("${line}")
done < <(docker compose -f "${COMPOSE_FILE}" ps --status running --services)

MISSING=()
for service in "${SERVICES[@]}"; do
  if ! printf '%s\n' "${RUNNING[@]}" | grep -qx "${service}"; then
    MISSING+=("${service}")
  fi
done

if (( ${#MISSING[@]} > 0 )); then
  echo "Services not running: ${MISSING[*]}" >&2
  docker compose -f "${COMPOSE_FILE}" ps -a
  exit 1
fi

if printf '%s\n' "${SERVICES[@]}" | grep -qx "kafka"; then
  echo "==> Checking Kafka broker API"
  docker exec kafka kafka-broker-api-versions --bootstrap-server localhost:9092 >/dev/null
fi

if [[ "${COMPOSE_FILE}" == *"docker-compose.app.yml" ]]; then
  echo "==> Checking HTTP endpoints"
  URLS=(
    "http://localhost:8080/actuator/health"
    "http://localhost:8081/actuator/health"
    "http://localhost:8082/actuator/health"
    "http://localhost:8083/actuator/health"
    "http://localhost:3000/login"
    "http://localhost:9090/-/ready"
    "http://localhost:8025/"
  )

  for url in "${URLS[@]}"; do
    code="$(curl -sS -o /dev/null -w '%{http_code}' "${url}" || true)"
    if [[ "${code}" != "200" ]]; then
      echo "Endpoint check failed: ${url} (HTTP ${code})" >&2
      exit 1
    fi
    echo "OK ${url}"
  done
fi

echo "Smoke check passed."
