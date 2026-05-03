#!/usr/bin/env bash
set -euo pipefail

COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.app.yml}"

echo "Stopping MailHog to force notification channel failures"
docker compose -f "$COMPOSE_FILE" stop mailhog >/dev/null

VALUE=45 COUNT=3 scripts/demo-anomaly.sh

echo "MailHog is stopped. Watch notifications_sent_total{status=\"failure\"}."
echo "Bring it back with: docker compose -f ${COMPOSE_FILE} start mailhog"
