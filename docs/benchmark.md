# Benchmark Report

## Cel

Weryfikacja stabilnosci pipeline przy obciazeniu >= 200 eventow/s przez 10 minut.

## Srodowisko testowe

- CPU: lokalny laptop (uzupelnij model)
- RAM: (uzupelnij)
- Docker Desktop: (uzupelnij wersje)
- Java: 21
- Kafka: 7.5.0
- TimescaleDB: pg16
- Redis: 7.2

## Metodologia

1. Uruchom caly stack:

```bash
docker compose -f docker-compose.app.yml up --build -d
```

2. Zwieksz rate generatora:
- obniz `simulator.interval-ms` i/lub zwieksz liczbe urzadzen.

3. Zbieraj metryki przez 10 minut:
- `telemetry_ingested_total`
- `alerts_generated_total`
- `notifications_sent_total`
- `kafka_consume_errors_total`

4. Monitoruj:
- Grafana dashboard
- DLQ topiki: `raw-telemetry-dlt`, `alerts-dlt`

## Wyniki (szablon)

| Metryka | Wartosc | Uwagi |
|---|---:|---|
| Sredni throughput ingest | TBD | eventow/s |
| P95 opoznienie alertu | TBD | ms |
| Bledy konsumpcji (DLQ) | TBD | lacznie |
| Failed notifications | TBD | lacznie |

## Kryteria zaliczenia

- Brak crashy mikroserwisow.
- Stabilny throughput >= 200 eventow/s przez 10 minut.
- Brak niekontrolowanego wzrostu lag/DLQ.
- Dashboard odzwierciedla throughput i bledy.

## Wnioski

(Uzupelnij po pomiarach: bottleneck, rekomendacje, dalsze kroki.)
