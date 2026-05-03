# IoT Telemetry Platform

Rozproszona platforma do akwizycji, analizy i wizualizacji danych telemetrycznych IoT w czasie rzeczywistym.

## Co jest w repo

- `iot-simulator` - generator danych telemetrycznych i anomalii.
- `telemetry-ingest-service` - konsumpcja telemetrii, zapis do TimescaleDB, aktualizacja Redis.
- `alert-detection-service` - detekcja anomalii, deduplikacja alertow, publikacja alertow.
- `notification-service` - wysylka powiadomien (email/webhook), retry, idempotencja.
- `common` - wspolne eventy, modele i stale topicow Kafka.
- `grafana` - provisioning datasource + dashboard.
- `helm/iot-platform` - chart Helm (w tym opcjonalne KEDA ScaledObject).

## Przeplyw danych

`iot-simulator -> raw-telemetry -> (ingest + alert-detection) -> alerts -> notification`

Dodatkowe topiki DLQ:
- `raw-telemetry-dlt`
- `alerts-dlt`

## Szybki start (lokalnie)

Wymagania:
- Java 21
- Docker + Docker Compose

1. Uruchom infrastrukture:

```bash
docker compose -f docker-compose.infra.yml up -d
```

2. Uruchom serwisy aplikacyjne (osobne terminale):

```bash
./mvnw -pl iot-simulator spring-boot:run
./mvnw -pl telemetry-ingest-service spring-boot:run
./mvnw -pl alert-detection-service spring-boot:run
./mvnw -pl notification-service spring-boot:run
```

3. Otworz Grafane: `http://localhost:3000` (`admin` / `admin`).

4. Otworz MailHog: `http://localhost:8025`.

5. Otworz Prometheus: `http://localhost:9090`.

## One-command stack (infra + aplikacje)

```bash
docker compose -f docker-compose.app.yml up --build
```

Po starcie uruchom szybki smoke-check:

```bash
./scripts/smoke-check.sh docker-compose.app.yml
./scripts/verify-observability.sh
```

## Testy

```bash
./mvnw test
```

## Metryki i health

Kazdy serwis wystawia Actuator + Prometheus pod:
- `/actuator/health`
- `/actuator/prometheus`

Prometheus powinien widziec metryki:
- `telemetry_ingested_total`
- `alerts_generated_total`
- `notifications_sent_total`
- `kafka_consume_errors_total`

Domyslne porty:
- simulator: `8080`
- ingest: `8081`
- alert-detection: `8082`
- notification: `8083`

## Redis kontrakty

- `device:state:{deviceId}` - ostatni stan urzadzenia.
- `alerts:active` - zbior aktywnych alertow (format `deviceId:metricType`).
- `alert:dedup:{deviceId}:{metricType}:{severity}` - anty-flood dla alertow.
- `notification:dedup:{deviceId}:{metricType}:{severity}` - idempotencja notyfikacji.

## Demo checklist (obrona)

Pelny opis scenariuszy jest w `docs/demo-scenarios.md`.

1. **Scenariusz normalny**:
- stabilny throughput telemetrii,
- brak wzrostu DLT,
- dashboard pokazuje dane i alert rate.

2. **Skok anomalii**:
- uruchom `./scripts/demo-anomaly.sh`,
- obserwuj wzrost `alerts_generated_total` i powiadomien.

3. **Awaria kanalu notyfikacji**:
- uruchom `./scripts/demo-notification-failure.sh`,
- pokaz retry i wzrost `notifications_sent_total{status="failure"}`,
- pokaz ewentualne komunikaty DLT.

4. **Wadliwy event + DLQ**:
- uruchom `./scripts/demo-invalid-telemetry.sh`,
- pokaz wzrost `kafka_consume_errors_total{service="ingest-service"}`,
- sprawdz topic `raw-telemetry-dlt`.

## CI

Workflow: `.github/workflows/ci.yml`
- buduje i testuje wszystkie moduly Maven,
- uruchamia szybki smoke build artefaktow.

## Helm / KEDA

Chart: `helm/iot-platform`

Instalacja przykladowa:

```bash
helm upgrade --install iot-platform ./helm/iot-platform
```

Opcjonalne KEDA:

```bash
helm upgrade --install iot-platform ./helm/iot-platform --set keda.enabled=true
```
