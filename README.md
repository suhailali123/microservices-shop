# ShopDesk | Event-Driven E-Commerce Microservices

> A production-style e-commerce platform that **never oversells stock**, **never loses an order event**, and **automatically recovers when a payment fails**. It runs locally with one `docker compose` command.

![Java](https://img.shields.io/badge/Java-17-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F) ![Kafka](https://img.shields.io/badge/Kafka-event--driven-black) ![Angular](https://img.shields.io/badge/Angular-19-DD0031) ![Keycloak](https://img.shields.io/badge/Auth-Keycloak%20OIDC%2FPKCE-blue) ![Observability](https://img.shields.io/badge/Observability-Prometheus%20%7C%20Grafana%20%7C%20Zipkin-purple)

## The 30-second summary

ShopDesk is a 7-service system built to solve the problems that break real checkout and payment flows. Each one is solved with a named, industry-standard pattern:

| Real-world problem | How ShopDesk solves it |
|---|---|
| Two customers buy the last item at the same time | **Pessimistic row locking** in SKU order (no deadlocks, no overselling) |
| Database saves the order but Kafka publish fails | **Transactional outbox**: the event is written in the same DB transaction, then relayed to Kafka |
| Payment is declined after stock was reserved | **Saga compensation**: stock is released directly, with a Kafka-backed retry if that call fails |
| A client retries a payment request | **Idempotency keys**: the same key returns the stored result; reusing a key with different data is rejected |
| Kafka delivers an event twice | **Idempotent consumers** backed by `processed_events` tables |
| Slow product and inventory reads | **Redis cache-aside**, 10 min TTL, evict on write |
| Securing the API | **Keycloak** authorization-code flow with **PKCE S256**; the gateway validates JWTs as an OAuth2 resource server |
| "Is it healthy? Where is it slow?" | **Prometheus + Grafana + Zipkin** with a provisioned dashboard |

**Skills demonstrated:** distributed transactions, event-driven design, concurrency control, fault tolerance (Resilience4j), API security, observability, Dockerized infrastructure, integration testing with Testcontainers, CI.

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.3.5, Spring Cloud (Gateway, Eureka), Spring Security (OAuth2 resource server) |
| Messaging | Apache Kafka |
| Data | PostgreSQL (inventory, order, payment, notification), MongoDB (product catalog), Redis (cache) |
| Resilience | Resilience4j: circuit breaker, bulkhead, retry, timeouts |
| Identity | Keycloak (OIDC, PKCE) |
| Frontend | Angular 19 SPA |
| Observability | Micrometer, Prometheus, Grafana, Zipkin |
| Quality | JUnit, Testcontainers, GitHub Actions, Qodana |
| Infra | Docker Compose |

## Screenshots

| Checkout and order confirmation | Saga compensation |
|---|---|
| ![Order confirmed](docs/images/ui-order-confirmed.jpg) | ![Saga compensation](docs/images/ui-saga-compensation.jpg) |

| Cart checkout | Eureka service registry |
|---|---|
| ![Checkout cart](docs/images/ui-checkout-cart.jpg) | ![Eureka dashboard](docs/images/eureka-dashboard.jpg) |

## Architecture

```mermaid
flowchart LR
    Browser["Angular 19 SPA<br/>localhost:4200"] -->|"OIDC / PKCE S256"| KC["Keycloak<br/>localhost:8180"]
    Browser -->|"Bearer JWT"| GW["API Gateway<br/>localhost:8080"]
    GW --> EU["Eureka<br/>localhost:8761"]
    GW --> PROD["Product Service :8081"]
    GW --> INV["Inventory Service :8082"]
    GW --> ORD["Order Service :8084"]
    GW --> PAY["Payment Service :8083"]
    PROD --> MDB[("MongoDB<br/>product_service")]
    PROD --> RED[("Redis")]
    INV --> IPG[("PostgreSQL<br/>inventory_service")]
    INV --> RED
    ORD --> OPG[("PostgreSQL<br/>order_service + outbox")]
    PAY --> PPG[("PostgreSQL<br/>payment_service + outbox")]
    ORD -->|"reserve / release REST"| INV
    ORD -->|"charge REST"| PAY
    ORD -->|"notificationTopic"| KAFKA[["Kafka"]]
    ORD -->|"inventoryCompensationTopic<br/>if direct release fails"| KAFKA
    PAY -->|"paymentTopic"| KAFKA
    KAFKA -->|"OrderPlacedEvent"| NOT["Notification Service :8085"]
    KAFKA -->|"InventoryCompensationEvent"| INV
    NOT --> NPG[("PostgreSQL<br/>notification_service")]
```

### What happens when a customer places an order

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as Angular SPA
    participant GW as Gateway
    participant Order as Order Service
    participant Inventory as Inventory Service
    participant Payment as Payment Service
    participant DB as Order PostgreSQL
    participant Kafka
    participant Notify as Notification Service

    User->>UI: Submit cart
    UI->>GW: POST /api/order (JWT)
    GW->>Order: Validate JWT and route
    Order->>DB: Save initial order
    Order->>Inventory: POST /api/inventory/reserve
    Inventory->>Inventory: Lock SKU rows and decrement stock
    Order->>Payment: POST /api/payment (idempotency key)
    Payment->>Payment: Persist payment + payment outbox event
    Payment-->>Order: PAYMENT_COMPLETED or PAYMENT_FAILED
    alt Payment completed
        Order->>DB: Save CONFIRMED order + OrderPlacedEvent outbox
        Order-->>UI: CONFIRMED
        DB->>Kafka: Outbox relay publishes notificationTopic
        Kafka->>Notify: OrderPlacedEvent
        Notify->>Notify: Deduplicate and log confirmation
    else Payment failed
        Order->>Inventory: POST /api/inventory/release
        alt Direct release succeeds
            Order->>DB: Save CANCELLED order
        else Direct release fails
            Order->>DB: Save CANCELLED order + compensation outbox
            DB->>Kafka: Relay publishes inventoryCompensationTopic
            Kafka->>Inventory: InventoryCompensationEvent
            Inventory->>Inventory: Deduplicate and release reservation
        end
        Order-->>UI: CANCELLED
    end
```

## Services

| Service | Port | Data store | Role | Resilience / cache |
|---|---:|---|---|---|
| API Gateway | 8080 | None | JWT validation, CORS, Eureka routing | n/a |
| Discovery Server | 8761 | In-memory | Eureka service registry | n/a |
| Product | 8081 | MongoDB | Catalog CRUD | Redis cache, 10 min TTL, evict on write |
| Inventory | 8082 | PostgreSQL | Locked stock reservation and release; consumes compensation events | Redis cache, 10 min TTL |
| Payment | 8083 | PostgreSQL | Idempotent charging, payment outbox, publishes `paymentTopic` | n/a |
| Order | 8084 | PostgreSQL | Saga orchestration, order outbox, publishes notification and compensation events | Bulkhead (20), timeouts (3s/5s), circuit breaker (50% / 10 calls / 5s open), retry (2x, 200ms) |
| Notification | 8085 | PostgreSQL | Consumes `OrderPlacedEvent` with deduplication | n/a |

## Try it in 5 minutes

**Prerequisites:** Docker Desktop, JDK 17, Maven 3.8+, Node.js 20+, a Bash-compatible terminal.

**1. Start infrastructure and monitoring**

```bash
docker compose up -d postgres mongodb redis zookeeper kafka kafka-ui keycloak zipkin prometheus grafana
docker compose ps
```

The imported Keycloak realm creates the `shop` realm and a demo user: `shop-user` / `shop-password`.

**2. Start the backend** (one terminal each, Eureka first)

```bash
mvn -f discovery-server/pom.xml spring-boot:run
mvn -f api-gateway/pom.xml spring-boot:run
mvn -f product-service/pom.xml spring-boot:run
mvn -f inventory-service/pom.xml spring-boot:run
mvn -f order-service/pom.xml spring-boot:run
mvn -f payment-service/pom.xml spring-boot:run
mvn -f notification-service/pom.xml spring-boot:run
```

**3. Start the UI**

```bash
cd frontend && npm ci && npm start
```

Open http://localhost:4200, click **Sign in**, and use the demo user.

### Or test the API directly

```bash
TOKEN=$(curl -fsS -X POST 'http://localhost:8180/realms/shop/protocol/openid-connect/token' \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'grant_type=password' \
  --data-urlencode 'client_id=shop-client' \
  --data-urlencode 'username=shop-user' \
  --data-urlencode 'password=shop-password' \
  | node -e "let s='';process.stdin.on('data',d=>s+=d).on('end',()=>console.log(JSON.parse(s).access_token))")

# Create and stock a product (there is no seed data)
curl -fsS -X POST http://localhost:8080/api/product \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"skuCode":"DEMO-1","name":"Demo item","description":"Local smoke-test item","price":50.00}'

curl -i -X POST http://localhost:8080/api/inventory \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"skuCode":"DEMO-1","quantity":5}'
```

**Happy path:** expect `201 Created` with `status: "CONFIRMED"`.

```bash
curl -i -X POST http://localhost:8080/api/order \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"email":"buyer@example.com","items":[{"skuCode":"DEMO-1","quantity":1,"price":50.00}]}'
```

**Failure path (watch the saga compensate):** an order total above `10000` triggers `PAYMENT_FAILED`. Stock is released and the order returns `CANCELLED`.

```bash
curl -i -X POST http://localhost:8080/api/inventory \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"skuCode":"ROLLBACK-1","quantity":3}'

curl -i -X POST http://localhost:8080/api/order \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"email":"buyer@example.com","items":[{"skuCode":"ROLLBACK-1","quantity":1,"price":10001.00}]}'

curl "http://localhost:8080/api/inventory/check?skuCode=ROLLBACK-1"   # stock is back to 3
```

## Observability

| Tool | URL | Local login |
|---|---|---|
| Grafana (dashboard in the **Microservices** folder) | http://localhost:3000 | `admin` / `admin` |
| Prometheus | http://localhost:9090 | none |
| Zipkin (HTTP traces) | http://localhost:9411 | none |
| Kafka UI | http://localhost:8090 | none |
| Eureka | http://localhost:8761 | none |
| Keycloak Admin | http://localhost:8180 | `admin` / `admin` |

- All services expose `/actuator/prometheus`; Prometheus scrapes all seven every 15 seconds.
- The Grafana dashboard covers JVM heap, threads, circuit-breaker state, bulkhead availability, Kafka consumer lag, and HTTP request rate.
- Distributed tracing uses Micrometer Tracing with Brave and Zipkin (100% sampling locally).

## Testing and CI

```bash
mvn verify                      # all backend modules (Testcontainers needs Docker)
cd frontend && npm ci && npm run build
```

The order saga/outbox and payment flows are covered by integration tests running against real PostgreSQL via Testcontainers. GitHub Actions runs backend verification and the frontend build, and Qodana handles code-quality scanning.

The backend CI job uses `JAVA_TOOL_OPTIONS=-Dapi.version=1.40` so Docker Java's API setting reaches both Maven and its forked Testcontainers test JVM; the hosted Docker daemon rejects the client's older default API version. Local runs use the Docker API negotiated by your Docker Desktop installation.

## Design decisions and honest trade-offs

I built this to learn and demonstrate distributed-systems patterns, so here is what it guarantees and what a production rollout would still need.

**What it guarantees**
- Stock is never oversold (database row locks plus reservation IDs).
- Order and payment state change atomically with their outbox events.
- Event delivery is at-least-once with idempotent consumers, so effects are applied once.

**Known limits, and what I'd do next**

| Area | Today | Production next step |
|---|---|---|
| Outbox retries | Stops after 10 attempts and marks `FAILED` | Alerting plus a replay tool |
| Schema | `ddl-auto: update` | Flyway migrations |
| Kafka | Single local broker, no DLQ | Replication, TLS/auth, retry topics and DLQ |
| Tracing | HTTP only; trace context is not propagated through Kafka | Enable Spring Kafka observation |
| Pricing | Client sends price (demo behavior) | Server-authoritative pricing |
| Payments | Threshold-based simulation | Real PSP integration and reconciliation |
| Security | Keycloak `start-dev`, demo credentials, open service ports | Production IdP, TLS, secrets management, network policies |
| Metrics | Technical metrics only | Business counters (orders/min, failure rate) |
| Java | Java 17 (no virtual threads) | Move to JDK 21 and enable virtual threads |

## Persistence notes

- Postgres hosts four separate databases (`inventory_service`, `payment_service`, `notification_service`, `order_service`) on one local server.
- Product data lives in MongoDB; create products through the API before ordering.
- `docker compose down -v` deletes all local data, so use it only for a clean reset.

## Author

**Suhail Ali**, Senior Java Engineer | Spring Boot, Microservices, Payments

Karachi, Pakistan • suhail.knysys@gmail.com

[LinkedIn](https://www.linkedin.com/in/suhail-ali-bhutto-2655b4414) • [GitHub](https://github.com/suhailali123)