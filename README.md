# Shop microservices

A Java 21 / Spring Boot 3.3 multi-module reference project using synchronous Saga orchestration for inventory reservation and payment, plus Kafka events for notifications and compensation.

## Start locally

1. Install JDK 21, Maven 3.9+, and Docker Compose.
2. Start infrastructure: `docker compose up -d`.
3. Wait for PostgreSQL, MongoDB, Kafka, and Keycloak to become healthy/ready.
4. In the project root run `mvn clean test-compile` (run `mvn test` to execute Testcontainers integration tests; Docker must be running).
5. Start services in this order, each in a separate terminal: `discovery-server`, `product-service`, `inventory-service`, `payment-service`, `order-service`, `notification-service`, then `api-gateway`. For example:

   ```sh
   mvn -pl discovery-server spring-boot:run
   ```

   Use the same command with each module name above. Services register with Eureka at port 8761. The gateway listens on port 8080. PostgreSQL uses local development credentials `shop/shop`; do not use these defaults outside local development.

The Compose stack provides PostgreSQL (three databases), MongoDB, Kafka/Zookeeper, Kafka UI (`http://localhost:8090`), Keycloak (`http://localhost:8180`), Zipkin (`http://localhost:9411`), Prometheus (`http://localhost:9090`), and Grafana (`http://localhost:3000`, `admin/admin`). Prometheus scrapes `/actuator/prometheus` from local services. Configure the Prometheus data source in Grafana as `http://prometheus:9090`.

Keycloak imports a development realm `shop`, client `shop-client`, and user `shop-user` / `shop-password`. Request a token (password grant is enabled for local testing only):

```sh
curl -X POST http://localhost:8180/realms/shop/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  -d 'client_id=shop-client&grant_type=password&username=shop-user&password=shop-password'
```

Send the returned `access_token` as `Authorization: Bearer <token>` to the gateway. Direct service ports are product 8081, inventory 8082, payment 8083, order 8084, and notification 8085.

## Try the APIs

Create a product:

```sh
curl -X POST http://localhost:8080/api/product -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"name":"Coffee","description":"Whole bean","skuCode":"COFFEE-1","price":12.50}'
```

Seed stock, then create an order. Payment amounts over the configurable `PAYMENT_FAILURE_THRESHOLD` (default 10000) are deliberately declined to demonstrate rollback:

```sh
curl -X POST http://localhost:8080/api/inventory -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' -d '{"skuCode":"COFFEE-1","quantity":20}'

curl -X POST http://localhost:8080/api/order -H 'Authorization: Bearer <token>' \
  -H 'Content-Type: application/json' \
  -d '{"email":"buyer@example.com","items":[{"skuCode":"COFFEE-1","quantity":2,"price":12.50}]}'
```

Inventory reservations are keyed by order number and can be safely released once; a failed payment triggers immediate release, with Kafka compensation as a fallback if the inventory endpoint is unavailable. Successful orders publish `OrderPlacedEvent` to `notificationTopic`; the notification service logs the confirmation email. Payment requests are idempotent by order key.

## Service endpoints

| Service | Port | API |
|---|---:|---|
| Discovery server | 8761 | Eureka dashboard |
| API gateway | 8080 | JWT-protected routes |
| Product | 8081 | `/api/product` |
| Inventory | 8082 | `/api/inventory` |
| Payment | 8083 | `/api/payment` |
| Order | 8084 | `/api/order` |
| Notification | 8085 | Kafka consumer |
