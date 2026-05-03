# 1. Podstawowe informacje

## Nazwa projektu

**Rozproszona platforma do akwizycji, analizy i wizualizacji danych telemetrycznych z symulowanego środowiska IoT w czasie rzeczywistym**

## Cel projektu

Celem projektu jest stworzenie skalowalnego systemu informatycznego umożliwiającego zbieranie dużych wolumenów danych (metryk, zdarzeń) z rozproszonych czujników Internetu Rzeczy (IoT).

System ma rozwiązywać problem fragmentacji danych w inteligentnych budynkach, oferując:
- centralny punkt monitoringu wszystkich czujników,
- detekcję anomalii (np. nagły wzrost temperatury, wykrycie ruchu poza godzinami pracy),
- powiadamianie użytkownika w czasie rzeczywistym.

Zastosowanie generatora danych eliminuje konieczność inwestowania w fizyczną infrastrukturę czujników, jednocześnie pozwalając na testowanie scenariuszy brzegowych (awarie masowe, piki obciążenia).

## Krótki opis projektu

System zostanie zrealizowany w architekturze mikroserwisów z wykorzystaniem orkiestracji kontenerów. Funkcjonalnie projekt dzieli się na następujące obszary:

**Generowanie danych**
Moduł symulatora emulujący zachowanie setek czujników IoT, generujący realistyczne przebiegi zmiennych (temperatura, ciśnienie, wilgotność) oraz losowe zdarzenia awaryjne.

**Ingestia i persystencja danych**
Odbiór strumienia danych telemetrycznych, ich walidacja oraz zapis do bazy danych szeregów czasowych. Równoległa aktualizacja pamięci podręcznej zapewnia szybki dostęp do bieżącego stanu urządzeń.

**Detekcja anomalii**
Analiza napływających danych pod kątem przekroczeń progów i nietypowych wzorców. Generowanie zdarzeń alertowych w przypadku wykrycia nieprawidłowości.

**Powiadamianie**
Dostarczanie powiadomień o alertach do użytkowników poprzez różne kanały (email, webhook, integracje z komunikatorami).

**Wizualizacja**
Dashboardy umożliwiające podgląd metryk w czasie rzeczywistym, wykresy trendów oraz przegląd historii alertów.

Kluczowym aspektem jest zapewnienie wysokiej przepustowości, odporności na błędy oraz możliwości niezależnego skalowania poszczególnych komponentów.

## Analiza konkurencji

### ThingsBoard

**Zalety:** Kompleksowa platforma IoT typu open-source z gotowymi widgetami do wizualizacji, wsparciem dla wielu protokołów (MQTT, CoAP, HTTP) oraz wbudowanym silnikiem reguł.

**Wady:** Bardzo rozbudowana i skomplikowana architektura utrudniająca modyfikacje. Krzywa uczenia się jest stroma, a zrozumienie wewnętrznych mechanizmów przetwarzania zdarzeń wymaga znacznego nakładu czasu. Dla celów edukacyjnych stanowi "czarną skrzynkę".

### AWS IoT Core + Kinesis

**Zalety:** Bezserwerowa obsługa milionów urządzeń, automatyczne skalowanie, integracja z całym ekosystemem AWS (Lambda, S3, TimeStream).

**Wady:** Logika przetwarzania jest ukryta w zarządzanych usługach chmurowych. W kontekście pracy dyplomowej celem jest demonstracja umiejętności samodzielnej implementacji mechanizmów kolejkowania i przetwarzania strumieniowego, a nie konfiguracji gotowych usług. Dodatkowo generuje koszty przy większej skali testów.

### Azure IoT Hub

**Zalety:** Podobnie jak AWS - pełna integracja z ekosystemem Microsoft, wsparcie dla Edge computing.

**Wady:** Te same co AWS - abstrakcja ukrywa szczegóły implementacyjne istotne z punktu widzenia edukacyjnego.

### Rozwiązanie projektowane

**Zalety:** Własna implementacja logiki przetwarzania strumieniowego daje pełną kontrolę nad kodem i umożliwia głębokie zrozumienie architektury event-driven. Zastosowanie symulatora pozwala na łatwe testowanie scenariuszy brzegowych (nagły skok obciążenia, awarie kaskadowe, utrata połączenia), co jest trudne do uzyskania w gotowych platformach. Projekt może być uruchomiony lokalnie bez ponoszenia kosztów chmurowych.

**Wady:** Mniejsza dojrzałość rozwiązania w porównaniu z komercyjnymi platformami. Wymaga samodzielnej konfiguracji integracji między komponentami.

## Wykaz zastosowanych technologii

- **Java 21** - język programowania
- **Spring Boot 3.2** - framework aplikacyjny
- **Spring Cloud** - wsparcie dla architektury mikroserwisowej
- **Apache Kafka 3.6** - rozproszony broker komunikatów
- **TimescaleDB 2.14** - baza danych szeregów czasowych (rozszerzenie PostgreSQL, automatyczne partycjonowanie, funkcje analityczne)
- **Redis 7.2** - pamięć podręczna (bieżący stan urządzeń, aktywne alerty)
- **Hibernate 6.4** - mapowanie obiektowo-relacyjne (operacje CRUD)
- **Liquibase 4.x** - migracje schematu bazy danych (tworzenie hypertables, polityk retencji)
- **Docker** - konteneryzacja aplikacji
- **Kubernetes** - orkiestracja kontenerów (środowisko produkcyjne)
- **KEDA 2.x** - autoskalowanie oparte o metryki Kafki (consumer lag)
- **Helm** - zarządzanie pakietami Kubernetes
- **Grafana 10.x** - wizualizacja metryk, dashboardy, alerting

## Opis stosu technologicznego i uzasadnienie wybranych technologii

### Powiązania pomiędzy elementami stosu technologicznego

System oparty jest na architekturze sterowanej zdarzeniami (event-driven), w której poszczególne technologie tworzą spójny ekosystem.

**Java 21** stanowi fundament warstwy aplikacyjnej. **Spring Boot 3.2** dostarcza framework do budowy mikroserwisów, integrując się z pozostałymi technologiami poprzez dedykowane moduły: **Spring Kafka** zapewnia abstrakcję nad Apache Kafka (producenci i konsumenci), **Spring Data Redis** umożliwia operacje na pamięci podręcznej, a **Spring Data JPA** z **Hibernate** realizuje dostęp do bazy danych.

**Apache Kafka** pełni rolę centralnego brokera komunikatów, zapewniając asynchroniczną komunikację między komponentami systemu. Kafka integruje się z aplikacjami Spring Boot poprzez bibliotekę Spring Kafka, która oferuje wysokopoziomowe API do publikowania i konsumowania wiadomości.

**TimescaleDB** jako rozszerzenie PostgreSQL jest w pełni kompatybilne ze standardowymi sterownikami JDBC, co umożliwia bezproblemową integrację z Hibernate. **Liquibase** zarządza schematem bazy, wykonując migracje SQL specyficzne dla TimescaleDB (tworzenie hypertables, polityki retencji), których Hibernate nie obsługuje natywnie.

**Redis** komunikuje się z aplikacjami Spring Boot poprzez Spring Data Redis, wykorzystując protokół RESP. Przechowuje dane w strukturach klucz-wartość, setach i hashach.

**Grafana** łączy się bezpośrednio z TimescaleDB wykorzystując wbudowany datasource typu PostgreSQL. Wykonuje zapytania SQL, w tym funkcje specyficzne dla TimescaleDB, bez pośrednictwa warstwy aplikacyjnej.

**Kubernetes** orkiestruje wszystkie komponenty uruchomione jako kontenery **Docker**. **KEDA** rozszerza możliwości Kubernetes, integrując się z Kafką poprzez metryki consumer lag i udostępniając je dla mechanizmu Horizontal Pod Autoscaler.

**Helm** pakuje manifesty Kubernetes w reużywalne charty, parametryzując konfigurację środowiskową (adresy, porty, limity zasobów).

### Uzasadnienie wyboru technologii

**Java 21 i Spring Boot 3.2** zostały wybrane jako przemysłowy standard do budowania skalowalnych systemów backendowych. Spring Boot zapewnia szybki start projektu, wbudowaną obsługę Kafki (Spring Kafka), łatwą integrację z Redis (Spring Data Redis) oraz wsparcie dla konteneryzacji. Virtual Threads (Project Loom) w Javie 21 umożliwiają wydajną obsługę wielu równoczesnych operacji I/O.

**Apache Kafka** stanowi kluczowy element architektury. W systemach IoT dane napływają w sposób ciągły i często z nieprzewidywalnym natężeniem. Tradycyjne API REST mogłoby ulec przeciążeniu przy nagłym skoku danych. Kafka działa jako bufor wygładzający piki obciążenia, umożliwiając przetwarzanie komunikatów we własnym tempie. Mechanizm Consumer Groups pozwala na horyzontalne skalowanie - uruchomienie dodatkowych instancji serwisu przetwarzającego automatycznie rozkłada obciążenie między partycje.

**TimescaleDB 2.14** to rozszerzenie PostgreSQL zoptymalizowane pod kątem danych szeregów czasowych. Wybrano je zamiast surowego PostgreSQL z kilku powodów:
- automatyczne partycjonowanie (hypertables) eliminuje konieczność ręcznego tworzenia partycji,
- wbudowane funkcje agregacji czasowych umożliwiają efektywne zapytania analityczne,
- polityki retencji danych pozwalają na automatyczne usuwanie starych rekordów,
- pełna kompatybilność z PostgreSQL umożliwia użycie standardowych narzędzi, ORM i sterowników JDBC.
TimescaleDB stanowi kompromis między prostotą relacyjnej bazy danych a wydajnością dedykowanych rozwiązań time-series jak InfluxDB.

**Redis 7.2** pełni rolę szybkiej pamięci podręcznej dla bieżącego stanu systemu. Przechowuje ostatni odczyt każdego urządzenia oraz zbiór aktywnych alertów. Serwis przetwarzający wykorzystuje Redis do szybkiego dostępu do stanu urządzeń podczas detekcji anomalii. Redis oferuje również mechanizm Pub/Sub, który może być wykorzystany do rozszerzenia systemu o powiadomienia real-time.

**Grafana 10.x** została wybrana jako warstwa wizualizacji ze względu na natywne wsparcie dla TimescaleDB (jako datasource PostgreSQL) oraz bogaty ekosystem gotowych paneli i wizualizacji. Grafana umożliwia tworzenie interaktywnych dashboardów bez konieczności implementacji własnego interfejsu użytkownika, a wbudowany system alertów pozwala na powiadamianie o anomaliach wykrytych na poziomie zapytań SQL.

**Docker i Kubernetes** zapewniają przenośność i skalowalność. Docker Compose służy jako środowisko deweloperskie - pozwala uruchomić całą infrastrukturę jednym poleceniem. Kubernetes z Helm charts stanowi środowisko produkcyjne, umożliwiając:
- automatyczne skalowanie serwisów przetwarzających w odpowiedzi na rosnącą kolejkę Kafki (poprzez KEDA),
- self-healing - automatyczny restart uszkodzonych podów,
- rolling updates - wdrażanie nowych wersji bez przestoju.

**Liquibase** zarządza schematem bazy danych, co jest szczególnie istotne w przypadku TimescaleDB - Hibernate nie obsługuje tworzenia hypertables ani polityk retencji, dlatego te elementy są definiowane w migracjach Liquibase, a Hibernate służy wyłącznie do operacji CRUD.

---

# 2. Kluczowe zagadnienia związane z realizacją projektu

## 2.1. Implementacja symulatora urządzeń IoT (Data Generator)

Symulator stanowi źródło danych dla całego systemu. Zamiast fizycznych czujników, zostanie zaimplementowany wielowątkowy serwis w Javie, który emuluje zachowanie floty urządzeń IoT.

### Architektura symulatora

Symulator wykorzystuje `ScheduledExecutorService` do cyklicznego generowania i wysyłania danych. Każde wirtualne urządzenie jest reprezentowane przez obiekt `VirtualDevice`, który utrzymuje swój stan i generuje pomiary zgodnie z zdefiniowanym profilem.

```java
@Service
public class IoTSimulatorService {

    private final KafkaTemplate<String, TelemetryEvent> kafkaTemplate;
    private final List<VirtualDevice> devices;

    @Scheduled(fixedRate = 1000) // co 1 sekundę
    public void generateTelemetry() {
        devices.parallelStream()
            .map(VirtualDevice::generateReading)
            .forEach(event -> kafkaTemplate.send("raw-telemetry",
                                                  event.getDeviceId(),
                                                  event));
    }
}
```
*Listing 1: Serwis symulatora IoT z cyklicznym generowaniem danych*

### Algorytmy generowania realistycznych danych

Aby dane były realistyczne, zastosowano kombinację funkcji matematycznych:

- **Symulacja cyklu dobowego:** Funkcja sinusoidalna modeluje naturalne wahania temperatury w ciągu doby (minimum o 4:00, maksimum o 16:00), z dodanym szumem losowym ±0.5°C dla realizmu.
- **Modelowanie anomalii:** System z konfiguralnym prawdopodobieństwem (domyślnie 1%) generuje wartości przekraczające progi, co pozwala testować mechanizm alertów.

## 2.2. Architektura strumieniowa z Apache Kafka

### Przepływ danych między mikroserwisami

```
                                    ┌──────────────────────┐
                                    │  Telemetry Ingest    │──▶ TimescaleDB
                               ┌───▶│      Service         │──▶ Redis
                               │    └──────────────────────┘
┌───────────────┐              │
│ IoT Simulator │──▶ [raw-telemetry]
└───────────────┘              │    ┌──────────────────────┐
                               └───▶│  Alert Detection     │──▶ [alerts]
                                    │      Service         │        │
                                    └──────────────────────┘        │
                                                                    ▼
                                                           ┌──────────────────┐
                                                           │   Notification   │──▶ Email
                                                           │     Service      │──▶ Webhook
                                                           └──────────────────┘
```
*Rysunek 1: Architektura przepływu danych między mikroserwisami*

Kluczową cechą architektury jest to, że topic `raw-telemetry` jest konsumowany przez dwa niezależne mikroserwisy (Ingest i Alert Detection), z których każdy należy do osobnej Consumer Group. Dzięki temu oba serwisy otrzymują pełny strumień danych i mogą być skalowane niezależnie.

### Konfiguracja Consumer Groups

Kafka Consumer Groups umożliwiają skalowanie horyzontalne. Topic `raw-telemetry` jest podzielony na N partycji. Każda instancja mikroserwisu w ramach tej samej grupy konsumentów otrzymuje podzbiór partycji. Konfiguracja Spring Kafka obejmuje ustawienie liczby wątków konsumenckich oraz włączenie przetwarzania wsadowego (`batchListener`).

### Telemetry Ingest Service - konsumer

```java
@Service
public class TelemetryIngestService {

    private final TelemetryRepository telemetryRepository;
    private final DeviceStateService deviceStateService;

    @KafkaListener(topics = "raw-telemetry", groupId = "ingest-service")
    public void ingestTelemetry(List<TelemetryEvent> events) {
        // Zapis do TimescaleDB
        telemetryRepository.saveBatch(events);

        // Aktualizacja cache w Redis
        events.forEach(deviceStateService::updateDeviceState);
    }
}
```
*Listing 2: Konsumer Telemetry Ingest Service z zapisem do bazy i cache*

Alert Detection Service konsumuje ten sam topic w ramach osobnej grupy (`alert-detection-service`), filtrując zdarzenia przez detektor anomalii i publikując alerty do topicu `alerts`.

Jeśli jedna instancja mikroserwisu nie nadąża z przetwarzaniem, uruchomienie dodatkowej instancji powoduje automatyczny rebalancing - Kafka rozdziela partycje między konsumentów tej samej grupy.

## 2.3. Warstwa cache z Redis (Telemetry Ingest Service)

Telemetry Ingest Service przy każdym zapisie do bazy aktualizuje również stan urządzenia w Redis. Dzięki temu inne komponenty systemu mogą szybko uzyskać dostęp do ostatniego pomiaru bez obciążania TimescaleDB.

**Przechowywanie bieżącego stanu urządzeń:** Każde urządzenie ma przypisany klucz w Redis (`device:{id}:latest`) zawierający ostatni odczyt, timestamp i status. Klucze mają ustawiony TTL (Time To Live), co automatycznie usuwa nieaktywne urządzenia.

**Zarządzanie aktywnymi alertami:** Redis Set (`alerts:active`) przechowuje identyfikatory urządzeń w stanie alarmowym, umożliwiając szybkie sprawdzenie, czy dla danego urządzenia istnieje aktywny alert.

## 2.4. Składowanie danych w TimescaleDB (Telemetry Ingest Service)

### Zarządzanie schematem z Liquibase

Hibernate z opcją `ddl-auto` nie obsługuje specyficznych funkcji TimescaleDB (hypertables, polityki retencji). Dlatego schemat bazy danych jest zarządzany przez Liquibase, a Hibernate (z `ddl-auto: validate`) służy wyłącznie do operacji CRUD na danych.

### Hypertables - automatyczne partycjonowanie

TimescaleDB wprowadza koncept hypertables - tabel automatycznie partycjonowanych po czasie. Schemat tworzony jest przez migrację Liquibase:

```xml
<!-- db/changelog/001-create-telemetry-hypertable.xml -->
<changeSet id="001" author="developer">
    <sql>
        CREATE TABLE telemetry (
            device_id VARCHAR(50) NOT NULL,
            metric_type VARCHAR(30) NOT NULL,
            value DOUBLE PRECISION NOT NULL,
            timestamp TIMESTAMPTZ NOT NULL
        );

        SELECT create_hypertable('telemetry', 'timestamp',
               chunk_time_interval => INTERVAL '7 days');

        CREATE INDEX idx_telemetry_device_time
            ON telemetry (device_id, timestamp DESC);
    </sql>
</changeSet>

<changeSet id="002" author="developer">
    <sql>
        SELECT add_retention_policy('telemetry', INTERVAL '30 days');
    </sql>
</changeSet>
```
*Listing 3: Migracja Liquibase tworząca hypertable z polityką retencji*

TimescaleDB automatycznie tworzy i zarządza partycjami (chunks) w tle - nie wymaga to żadnej dodatkowej logiki aplikacyjnej.

### Agregacje czasowe i polityka retencji

TimescaleDB oferuje funkcję `time_bucket()` do efektywnych agregacji w przedziałach czasowych (np. średnia temperatura co 5 minut). Polityka retencji (`add_retention_policy`) automatycznie usuwa całe chunki starsze niż zdefiniowany okres (np. 30 dni), co jest znacznie wydajniejsze niż klasyczne `DELETE WHERE`.

### Batch Processing w warstwie aplikacji

Zapisywanie wsadowe (`JdbcTemplate.batchUpdate`) pozostaje istotne dla wydajności - zamiast pojedynczych insertów, dane są zapisywane partiami (np. po 100 rekordów) w jednej transakcji.

## 2.5. Alert Detection Service

Alert Detection Service to mikroserwis odpowiedzialny za analizę strumienia danych telemetrycznych i wykrywanie anomalii. Działa niezależnie od Telemetry Ingest Service, konsumując ten sam topic Kafki, ale w ramach osobnej Consumer Group.

### Implementacja wzorca Strategy

Zastosowano wzorzec Strategy do wyboru algorytmu detekcji anomalii, co umożliwia łatwe dodawanie nowych algorytmów bez modyfikacji głównej logiki serwisu:

```java
public interface AnomalyDetectionStrategy {
    boolean isAnomaly(TelemetryEvent event, DeviceProfile profile);
}

@Component
public class ThresholdStrategy implements AnomalyDetectionStrategy {

    @Override
    public boolean isAnomaly(TelemetryEvent event, DeviceProfile profile) {
        return event.getValue() > profile.getMaxThreshold() ||
               event.getValue() < profile.getMinThreshold();
    }
}

@Component
public class MovingAverageStrategy implements AnomalyDetectionStrategy {

    private final RedisTemplate<String, Double> redisTemplate;

    @Override
    public boolean isAnomaly(TelemetryEvent event, DeviceProfile profile) {
        String key = "device:" + event.getDeviceId() + ":avg";
        Double movingAvg = redisTemplate.opsForValue().get(key);

        if (movingAvg == null) return false;

        double deviation = Math.abs(event.getValue() - movingAvg);
        return deviation > profile.getDeviationThreshold();
    }
}
```
*Listing 4: Implementacja wzorca Strategy dla algorytmów detekcji anomalii*

### Generowanie alertów

Wykrycie anomalii powoduje utworzenie zdarzenia Alert z określoną ważnością (severity), które jest zapisywane do bazy danych (dla historii i Grafany) oraz publikowane do topicu `alerts` w Kafce (dla Notification Service).

## 2.6. Notification Service

Notification Service to mikroserwis odpowiedzialny za dostarczanie powiadomień o alertach do użytkowników końcowych. Konsumuje zdarzenia z topicu `alerts` i przekształca je w powiadomienia wysyłane różnymi kanałami.

### Architektura serwisu

```java
@Service
public class NotificationConsumer {

    private final List<NotificationChannel> channels;

    @KafkaListener(topics = "alerts", groupId = "notification-service")
    public void handleAlert(Alert alert) {
        NotificationRequest request = NotificationRequest.builder()
            .alertId(alert.getId())
            .deviceId(alert.getDeviceId())
            .severity(alert.getSeverity())
            .message(alert.getMessage())
            .timestamp(alert.getTimestamp())
            .build();

        channels.stream()
            .filter(channel -> channel.supports(alert.getSeverity()))
            .forEach(channel -> channel.send(request));
    }
}
```
*Listing 5: Konsumer Notification Service z dystrybucją do kanałów*

### Implementacja kanałów powiadomień

Zastosowano wzorzec Strategy dla różnych kanałów dostarczania powiadomień. Interfejs `NotificationChannel` definiuje metody `supports(severity)` (filtrowanie po ważności alertu) oraz `send(request)`. Implementacje obejmują:
- **EmailNotificationChannel** - wysyłka email dla alertów CRITICAL i WARNING
- **WebhookNotificationChannel** - wywołanie HTTP POST dla wszystkich alertów

### Obsługa błędów i retry

W przypadku niepowodzenia wysłania powiadomienia, serwis wykorzystuje mechanizm retry z exponential backoff (`@Retryable` z Spring Retry). Po wyczerpaniu prób, alert trafia do dead-letter queue lub bazy dla późniejszego przetworzenia.

## 2.7. Wdrożenie na Kubernetes

### Struktura Helm Chart

```
iot-platform/
├── Chart.yaml
├── values.yaml
└── templates/
    ├── simulator-deployment.yaml
    ├── ingest-service-deployment.yaml
    ├── alert-detection-deployment.yaml
    ├── notification-service-deployment.yaml
    ├── ingest-scaledobject.yaml      # KEDA ScaledObject
    ├── alert-detection-scaledobject.yaml
    ├── grafana-deployment.yaml
    ├── kafka-statefulset.yaml
    ├── timescaledb-statefulset.yaml
    ├── redis-deployment.yaml
    └── configmap.yaml
```
*Rysunek 2: Struktura Helm Chart dla platformy IoT*

### Autoskalowanie mikroserwisów z KEDA

Natywny HorizontalPodAutoscaler Kubernetes obsługuje jedynie metryki CPU i pamięci. Do skalowania opartego o metryki Kafki (consumer lag) wykorzystane zostanie **KEDA (Kubernetes Event-driven Autoscaling)**, które działa jako zewnętrzny Metrics Server dla klastra.

Każdy mikroserwis konsumujący z Kafki ma własny ScaledObject:

```yaml
# ingest-scaledobject.yaml (KEDA)
apiVersion: keda.sh/v1alpha1
kind: ScaledObject
metadata:
  name: ingest-service-scaler
spec:
  scaleTargetRef:
    name: ingest-service
  minReplicaCount: 2
  maxReplicaCount: 10
  triggers:
    - type: kafka
      metadata:
        bootstrapServers: kafka:9092
        consumerGroup: ingest-service
        topic: raw-telemetry
        lagThreshold: "1000"
---
# alert-detection-scaledobject.yaml (KEDA)
apiVersion: keda.sh/v1alpha1
kind: ScaledObject
metadata:
  name: alert-detection-scaler
spec:
  scaleTargetRef:
    name: alert-detection-service
  minReplicaCount: 1
  maxReplicaCount: 5
  triggers:
    - type: kafka
      metadata:
        bootstrapServers: kafka:9092
        consumerGroup: alert-detection-service
        topic: raw-telemetry
        lagThreshold: "500"
```
*Listing 6: Konfiguracja KEDA ScaledObject dla autoskalowania mikroserwisów*

KEDA monitoruje lag konsumenta Kafki dla każdego mikroserwisu niezależnie. Dzięki temu Telemetry Ingest Service (wymagający wysokiej przepustowości) może być skalowany agresywniej niż Alert Detection Service.

### Środowisko deweloperskie - ograniczone zasoby

Pełna architektura (Kafka + Zookeeper + TimescaleDB + Redis + mikroserwisy) uruchomiona na Minikube wymaga minimum 10-12 GB RAM. W przypadku ograniczeń sprzętowych środowiska deweloperskiego, zastosowana zostanie alternatywna konfiguracja:

**Plan A (pełne zasoby):** Cała infrastruktura w klastrze Kubernetes (Minikube/kind).

**Plan B (ograniczone zasoby):** Serwisy infrastrukturalne (Kafka, TimescaleDB, Redis, Grafana) uruchomione natywnie w Docker Compose, a jedynie mikroserwisy aplikacyjne wdrożone w Minikube. Mikroserwisy łączą się z infrastrukturą poprzez adresy hosta (`host.minikube.internal`). Takie podejście zachowuje architekturę mikroserwisową przy znacznie mniejszym zużyciu zasobów.

## 2.8. Warstwa wizualizacji z Grafana

Grafana stanowi warstwę prezentacji systemu, łącząc się bezpośrednio z TimescaleDB jako źródłem danych (datasource typu PostgreSQL z włączoną opcją `timescaledb: true`).

### Dashboard - przykładowe panele

Dashboardy wykorzystują funkcje TimescaleDB (np. `time_bucket()`) w zapytaniach SQL:
- **Wykres temperatury w czasie rzeczywistym** - agregacja średniej temperatury w interwałach 1-minutowych
- **Liczba aktywnych alertów** - grupowanie po severity (CRITICAL, WARNING, INFO)
- **Heatmapa statusu urządzeń** - klasyfikacja urządzeń jako online/warning/offline na podstawie czasu ostatniego odczytu

### Alerting w Grafanie

Grafana posiada wbudowany system alertów oparty o reguły zdefiniowane w YAML. Reguły wykonują zapytania SQL i sprawdzają warunki (np. średnia temperatura > próg przez określony czas), generując powiadomienia przez skonfigurowane kanały (email, Slack, webhook).

---

# 3. Aktualny status implementacji (repo)

Poniższa sekcja odzwierciedla aktualny stan kodu w repozytorium.

## 3.1. Zaimplementowane elementy

- Architektura mikroserwisowa działająca end-to-end (`iot-simulator`, `telemetry-ingest-service`, `alert-detection-service`, `notification-service`).
- Kafka topics: `raw-telemetry`, `alerts` oraz DLQ: `raw-telemetry-dlt`, `alerts-dlt`.
- Walidacja payloadów telemetrycznych i alertowych przed przetwarzaniem.
- Obsługa błędów konsumentów przez `DefaultErrorHandler` + `DeadLetterPublishingRecoverer`.
- Deduplikacja alertów (`alert:dedup:{fingerprint}`) i idempotencja notyfikacji (`notification:dedup:{fingerprint}`).
- Redis `alerts:active` do utrzymywania aktywnych stanów alarmowych.
- Actuator + Prometheus endpointy w każdym mikroserwisie.
- Metryki biznesowe:
  - `telemetry_ingested_total`
  - `alerts_generated_total{severity,metric}`
  - `notifications_sent_total{channel,status}`
  - `kafka_consume_errors_total{service}`
- Grafana:
  - dashboard telemetryczny (`iot-dashboard.json`)
  - dashboard obserwowalności (`iot-observability-dashboard.json`)
  - datasource: TimescaleDB + Prometheus.
- Docker:
  - `docker-compose.infra.yml` (infra + Prometheus + Grafana)
  - `docker-compose.app.yml` (infra + mikroserwisy)
  - Dockerfile dla każdego mikroserwisu.
- Helm chart (`helm/iot-platform`) z deploymentami/service/configmap/secret oraz opcjonalnym KEDA.
- CI workflow (`.github/workflows/ci.yml`) dla build + test + smoke package.

## 3.2. Artefakty operacyjne i uruchomienie

- Instrukcje uruchomienia i checklista demo znajdują się w `README.md`.
- Szablon raportu testów obciążeniowych znajduje się w `docs/benchmark.md`.

## 3.3. Zakres, który wymaga wyników eksperymentalnych

- Wyniki liczbowe benchmarku (throughput, latency, error-rate) muszą zostać uzupełnione po wykonaniu pomiarów na docelowym sprzęcie.
