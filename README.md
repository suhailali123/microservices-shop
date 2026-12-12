# Spring Boot 3 Event-Driven Microservices (`microservices-shop`)

A production-grade, multi-module **Spring Boot 3** e-commerce microservices platform implementing **Saga orchestration with compensating transactions**, **idempotent payment processing**, **OAuth2/JWT security via Keycloak**, **Apache Kafka event streaming**, and **full-stack observability** (Zipkin, Prometheus, Grafana).

---

## High-Level System Architecture

```mermaid
flowchart TD
    Client([Client / API Consumer]) -->|Bearer JWT| GW[API Gateway :8080]
    GW -.->|Validate Token| KC[(Keycloak OAuth2 :8180)]
    GW -.->|Service Discovery| Eureka[Eureka Discovery Server :8761]

    GW -->|/api/product| PS[Product Service]
    GW -->|/api/inventory| IS[Inventory Service]
    GW -->|/api/order| OS[Order Service]
    GW -->|/api/payment| PAY[Payment Service]

    PS --> Mongo[(MongoDB :27017)]
    IS --> PG[(PostgreSQL :5432)]
    OS --> PG
    PAY --> PG
    PS & IS --> Redis[(Redis :6379)]

    OS -->|1. Reserve Stock| IS
    OS -->|2. Charge Payment + Idempotency Key| PAY
    OS -->|Order state + Outbox row, same transaction| PG
    PAY -->|Payment state + Outbox row, same transaction| PG
    PG -.->|Scheduled Outbox Relay| Kafka[(Apache Kafka :9092)]
    Kafka -.->|Release Stock| IS
    Kafka --> NS[Notification Service]
    IS & NS -->|Deduplicate eventId| PG

    GW & PS & IS & OS & PAY & NS -.->|Distributed Traces| Zipkin[Zipkin :9411]
    GW & PS & IS & OS & PAY & NS -.->|Metrics| Prom[Prometheus :9090] --> Graf[Grafana :3000]
```

---

## Order Fulfillment Saga & Compensation Flow

`order-service` coordinates distributed consistency across `inventory-service` and `payment-service` without distributed two-phase commit (`2PC`) locks:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant GW as API Gateway (:8080)
    participant Order as Order Service
    participant Inv as Inventory Service
    participant Pay as Payment Service
    participant Kafka as Kafka Broker
    participant Notif as Notification Service

    User->>GW: POST /api/order (Bearer JWT)
    GW->>Order: Forward Request
    Order->>Order: Persist Order (PENDING)
    Order->>Inv: Reserve Inventory (reservationId, items)
    Inv-->>Order: Stock Reserved (200 OK)

    Order->>Pay: Charge Payment (orderNumber, amount, idempotencyKey)
    alt Payment Approved
        Pay->>Pay: Persist Payment (PAYMENT_COMPLETED)
        Pay->>Kafka: Publish PaymentEvent
        Pay-->>Order: PAYMENT_COMPLETED
        Order->>Order: Update Order (CONFIRMED)
        Order->>Kafka: Publish OrderPlacedEvent (notificationTopic)
        Kafka->>Notif: Consume OrderPlacedEvent
        Notif->>Notif: Send Order Confirmation Email
        Order-->>User: 201 Created (CONFIRMED)
    else Payment Declined / Timeout
        Pay-->>Order: PAYMENT_FAILED
        Order->>Kafka: Publish InventoryCompensationEvent
        Kafka->>Inv: Consume Compensation & Release Reserved Stock
        Order->>Order: Update Order (CANCELLED)
        Order-->>User: 422 / 409 Order Cancelled
    end
```

### Transactional Outbox Architecture

The order and payment services commit business data and serialized outbox rows in the same PostgreSQL transaction. A scheduled relay claims pending rows using `FOR UPDATE SKIP LOCKED`, publishes to Kafka, and marks them published only after broker acknowledgment. Failed sends remain pending for bounded retries, then move to `FAILED`. Notification and inventory consumers record `eventId` in their own `processed_events` table in the same transaction as their local handling, making at-least-once delivery safe.

```mermaid
flowchart LR
    App[Order / Payment Service] -->|One DB transaction| DB[(PostgreSQL\nbusiness row + outbox_events)]
    DB -->|PENDING, ordered by createdAt| Relay[Scheduled relay\nSKIP LOCKED]
    Relay -->|Kafka ack| Relay
    Relay -->|PUBLISHED / retry / FAILED| DB
    Relay --> Kafka[(Kafka)]
    Kafka --> Consumers[Inventory / Notification]
    Consumers -->|Atomic dedupe + handling| Dedupe[(processed_events)]
```

### Redis Cache-Aside

Product catalog/lookups and inventory availability reads use Redis cache-aside with JSON values and a 10-minute TTL. Reads populate cache from MongoDB/PostgreSQL on misses; product writes evict catalog/product entries, while stock mutations evict inventory entries. Cache is an optimization only—the databases remain the source of truth.

### Virtual Threads & Concurrency

All six HTTP-facing services enable Spring Boot virtual-thread support, allowing JDK 21+ to use Loom-backed executors for high concurrency. On JDK 17 the Java-version-conditional fallback supplies a bounded `AsyncTaskExecutor`, so the same reactor remains locally compilable and runnable. The order orchestrator additionally bounds downstream concurrency with Resilience4j bulkheads and applies per-service time limits to protect capacity from slow dependencies.

---

## Microservices & Infrastructure Matrix

| Component / Module | Port | Tech Stack & Datastore | Responsibility |
| :--- | :--- | :--- | :--- |
| **`discovery-server`** | `8761` | Spring Cloud Netflix Eureka | Service registry and health heartbeat tracking |
| **`api-gateway`** | `8080` | Spring Cloud Gateway + OAuth2 Resource Server | Single entry point, dynamic `lb://` routing, JWT verification |
| **`product-service`** | Dynamic | Spring Boot 3 + Spring Data MongoDB | Product catalog CRUD (`skuCode`, `name`, `description`, `price`) |
| **`inventory-service`** | Dynamic | Spring Boot 3 + PostgreSQL + Kafka | Stock management, atomic reservation, async rollback listener |
| **`payment-service`** | Dynamic | Spring Boot 3 + PostgreSQL + Kafka | Idempotent payment charging (`idempotencyKey`) & event publishing |
| **`order-service`** | Dynamic | Spring Boot 3 + PostgreSQL + Resilience4j | Saga orchestrator, circuit breaker/retry, order lifecycle |
| **`notification-service`** | Dynamic | Spring Boot 3 + Spring Kafka | Event-driven consumer for order confirmation notifications |
| **Infrastructure** | `5432`, `27017`, `9092`, `8180`, `9411`, `9090`, `3000`, `8090` | Docker Compose | PostgreSQL, MongoDB, Kafka + KRaft/ZK, Kafka UI, Keycloak, Zipkin, Prometheus, Grafana |

---

## Key Architectural Highlights (Interview Talking Points)
* **Idempotent Payments:** `payment-service` enforces a unique `idempotencyKey` per order (`order-{orderNumber}`), preventing duplicate charges during network retries.
* **Saga Compensation:** If payment fails or exceeds configured thresholds, `order-service` transitions the order to `CANCELLED` and emits an `InventoryCompensationEvent` to release reserved stock asynchronously.
* **Fault Tolerance:** Inter-service calls are protected with **Resilience4j** Circuit Breakers and Retries to prevent cascading failures.
* **Transactional Outbox:** Business writes and outgoing event records share a database commit; a lock-safe relay publishes asynchronously with bounded retries, while consumers deduplicate by event ID.
* **Distributed Cache-Aside:** Redis accelerates product and inventory reads with ten-minute TTLs and mutation-driven eviction, without replacing persistent storage as the source of truth.
* **High-Throughput Concurrency:** JDK 21+ runs on virtual threads; JDK 17 retains a bounded executor fallback, with bulkheads and time limits isolating downstream slowness.
* **Zero-Trust Edge Security:** `api-gateway` validates RS256 JWT tokens issued by **Keycloak** (`realm-shop.json`) before routing traffic downstream.
* **End-to-End Observability:** Micrometer Tracing propagates `traceId` and `spanId` across HTTP headers and Kafka records into **Zipkin**.

---

## Quick Start Guide

### 1. Start Infrastructure Containers
```bash
docker compose up -d
docker compose ps
```

### 2. Boot Microservices (in Startup Order)
1. `discovery-server` (wait until `http://localhost:8761` is active)
2. `product-service`, `inventory-service`, `payment-service`, `notification-service`
3. `order-service`, `api-gateway`

### 3. End-to-End API Verification (PowerShell)
```powershell
# 1. Obtain Bearer Token from Keycloak
\$token = (Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8180/realms/shop/protocol/openid-connect/token" `
  -ContentType "application/x-www-form-urlencoded" `
  -Body @{ client_id="shop-client"; grant_type="password"; username="suhail"; password="shop-password" }).access_token
$headers = @{ Authorization = "Bearer $token" }

# 2. Create Product & Seed Inventory
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/product" -Headers $headers -ContentType "application/json" `
  -Body '{"skuCode":"IPHONE-16","name":"iPhone 16","description":"Flagship phone","price":80.00}'

Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/inventory" -Headers \$headers -ContentType "application/json" `
  -Body '{"skuCode":"IPHONE-16","quantity":10}'

# 3. Place Order (Triggers Saga -> CONFIRMED)
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/order" -Headers $headers -ContentType "application/json" `
  -Body '{"email":"suhail.knysys@gmail.com","items":[{"skuCode":"IPHONE-16","quantity":1,"price":80.00}]}'
```
