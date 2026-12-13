# ShopDesk — Event-Driven E-Commerce Microservices Platform

[![CI Build Status](https://github.com)](https://github.com)
![Java](https://shields.io)
![Spring Boot](https://shields.io)
![Spring Cloud](https://shields.io)
![Angular](https://shields.io)
![Apache Kafka](https://shields.io)
![Keycloak](https://shields.io)

A production-grade, distributed **E-Commerce Microservices & Angular Workspace** engineered to solve real-world distributed systems challenges: **preventing inventory overselling**, **eliminating dual-write race conditions via the Transactional Outbox Pattern**, and **executing automatic Saga compensation when downstream payments fail**.

---

## Live Application & Distributed Systems Walkthrough

| End-to-End Order Confirmation (Keycloak PKCE + Saga) | Saga Rollback & Automatic Inventory Compensation |
| :---: | :---: |
| ![Order Confirmed](docs/images/ui-order-confirmed.jpg) | ![Saga Compensation](docs/images/ui-saga-compensation.jpg) |

| Multi-Item Checkout & Real-Time Cart | Netflix Eureka Service Discovery (All Services UP) |
| :---: | :---: |
| ![Checkout Cart](docs/images/ui-checkout-cart.jpg) | ![Eureka Dashboard](docs/images/eureka-dashboard.jpg) |

---

## System Architecture

```mermaid
flowchart LR
    UI["Angular 19 SPA<br/>(Port 4200)"] -->|OAuth2 / OIDC PKCE JWT| GW["Spring Cloud Gateway<br/>(Port 8080)"]
    GW <-->|Token Validation| KC["Keycloak IAM"]
    GW <-->|Service Discovery| EU["Netflix Eureka<br/>(Port 8761)"]

    GW --> PS["Product Service<br/>(Port 8081)"]
    GW --> IS["Inventory Service<br/>(Port 8082)"]
    GW --> OS["Order Service<br/>(Port 8084)"]

    PS --> MDB[("MongoDB")]
    PS <--> RED[("Redis Cache")]
    IS --> PG1[("PostgreSQL<br/>Inventory DB")]
    IS <--> RED
    OS --> PG2[("PostgreSQL<br/>Order + Outbox DB")]

    OS -.->|OutboxRelayWorker| KFK[["Apache Kafka"]]
    KFK --> PAY["Payment Service<br/>(Port 8083)"]
    KFK --> NOT["Notification Service<br/>(Port 8085)"]
    PAY -.->|Compensation Event| KFK
    KFK -.->|Restore Stock| IS
```

---

## Saga Orchestration & Transactional Outbox Flow

```mermaid
sequenceDiagram
    autonumber
    actor User as Shop User (Angular)
    participant GW as API Gateway
    participant Order as Order Service
    participant Inv as Inventory Service
    participant Pay as Payment Service
    participant Kafka as Apache Kafka

    User->>GW: POST /api/order (Bearer JWT)
    GW->>Order: Forward Authenticated Request
    Order->>Inv: Reserve Stock (Atomic Deduction)
    Inv-->>Order: Stock Reserved
    Order->>Order: Save Order + Outbox Event (Single ACID Tx)
    Order->>Pay: Process Payment
    alt Payment Approved
        Pay-->>Order: Payment CONFIRMED
        Order-->>User: 200 OK — Status: CONFIRMED
        Order->>Kafka: OutboxRelayWorker Publishes OrderConfirmedEvent
        Kafka->>Inv: Commit Reservation & Evict Cache
    else Payment Declined / Timeout
        Pay-->>Order: Payment FAILED
        Order->>Kafka: Publish Compensation Event
        Kafka->>Inv: Release Reserved Stock (Idempotent)
        Order-->>User: Status: CANCELLED (Inventory Compensated)
    end
```

---

## Microservices & Infrastructure Topology

| Service / Component | Port | Persistence / Engine | Core Engineering Responsibilities |
| :--- | :---: | :--- | :--- |
| **Angular Frontend (`shopdesk`)** | `4200` | Angular 19, TypeScript | PKCE authentication, product catalog, stock management, multi-item checkout cart |
| **API Gateway** | `8080` | Spring Cloud Gateway | Centralized routing, JWT resource server validation, CORS, Resilience4j circuit breaking |
| **Discovery Server** | `8761` | Netflix Eureka | Dynamic service registration and client-side load balancing |
| **Product Service** | `8081` | MongoDB + Redis | High-throughput product catalog CRUD with cache-aside Redis invalidation |
| **Inventory Service** | `8082` | PostgreSQL + Redis | Atomic stock reservation, idempotent event deduplication (`processed_events`), restocking |
| **Payment Service** | `8083` | PostgreSQL + Kafka | Payment authorization and failure simulation to trigger Saga rollback |
| **Order Service** | `8084` | PostgreSQL + Kafka | Order lifecycle state machine, **Transactional Outbox** table, scheduled `OutboxRelayWorker` |
| **Notification Service** | `8085` | Kafka Consumer | Asynchronous customer order confirmation alerts |

---

## Engineering Decisions & Production Patterns

1. **Zero Dual-Write Bugs (Transactional Outbox Pattern):** `order-service` persists the order and an `OutboxEvent` row within the **same local ACID transaction**, while `OutboxRelayWorker` guarantees at-least-once delivery to Apache Kafka.
2. **Idempotent Consumers:** Both `inventory-service` and `notification-service` track processed event IDs in a `processed_events` table so duplicate Kafka redeliveries never double-deduct stock or send duplicate emails.
3. **Graceful Degradation (Resilience4j):** Configured timeouts, retries, and circuit breakers prevent cascading failures across service boundaries.
4. **Full-Stack CI Pipeline:** Every push triggers `.github/workflows/ci.yml` to compile, test, and verify all Spring Boot modules and the Angular production bundle.

---

## Quick Start (Local Development)

### Prerequisites
* **Java 17+** & **Maven 3.8+**
* **Node.js 20+** & **npm**
* **Docker Desktop**

### 1. Start Core Infrastructure
```bash
docker compose up -d keycloak postgres mongodb redis kafka zookeeper
```

### 2. Start Backend Microservices (In Order)
```bash
# 1. Service Discovery
cd discovery-server && mvn spring-boot:run

# 2. API Gateway
cd api-gateway && mvn spring-boot:run

# 3. Domain & Event Microservices
cd product-service && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
```

### 3. Launch Angular Workspace
```bash
cd frontend
npm install
npm start
```
Navigate to **`http://localhost:4200`**, sign in with Keycloak (`shop-user`), and test both successful checkouts and payment failure rollbacks.

---

## Author

**Suhail Ali**  
Senior Full Stack Engineer | Java, Spring Boot, Angular/React | Microservices & Payments  
Karachi, Pakistan • suhail.knysys@gmail.com  
LinkedIn: [linkedin.com/in/suhail-ali-bhutto-2655b4414](https://linkedin.com)  
GitHub: [github.com/suhailali123](https://github.com/suhailali123)