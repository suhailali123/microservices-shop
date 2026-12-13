🛒 Order Management & Inventory Microservices Platform

An enterprise-grade, event-driven Full-Stack E-Commerce Microservices Platform built with Java 17+, Spring Boot 3/4, Spring Cloud, Apache Kafka, Keycloak, Docker, and Angular.
Designed with real-world distributed systems patterns—including Idempotent Order Creation, Atomic Stock Deduction, Saga Compensation, API Gateway Security (OAuth 2.0 / OIDC), and Distributed Caching—to prevent overselling, handle downstream failures gracefully, and ensure zero lost events under high concurrency.

🌟 Key Highlights for Recruiters & Engineering Teams

• Production-Grade Distributed Architecture: Decoupled domain microservices (Product, Inventory, Order, Payment, Notification) orchestrated via Spring Cloud Gateway, Spring Cloud Config, and Netflix Eureka service discovery.
• Zero-Trust Security (Keycloak OAuth 2.0 / OIDC PKCE): JWT validation at the API Gateway and across downstream services with USER / ADMIN role-based access control and secure token relay.
• Fault Tolerance & Resilience (Resilience4j): Configured circuit breakers, retries, and timeouts; degrades gracefully during outages with 503 Service Unavailable + Retry-After headers while passing through 4xx business validation errors.
• Event-Driven Reliability & Compensation: Asynchronous event streaming via Apache Kafka for order confirmations and automatic stock restoration when payment fails after checkout.
• High-Concurrency Data Integrity: Prevents overselling and duplicate orders using atomic stock updates, idempotency keys, Redis caching, and polyglot persistence (PostgreSQL + MongoDB).
• Automated CI/CD & Observability: GitHub Actions pipeline builds and tests all services on every push, backed by Zipkin distributed tracing, Micrometer, Prometheus, and Grafana.

🏗️ System Architecture

Show Code
Download diagram SVG

🛠️ Tech Stack


Layer	Technologies
Backend
Java 17+, Spring Boot 3/4, Spring Cloud (Gateway, Eureka, Config, OpenFeign), Spring Security, Resilience4j
Frontend
Angular, TypeScript, RxJS, HTML5, CSS3
Messaging & Streaming
Apache Kafka, Zookeeper, Event-Driven Choreography & Compensation
Databases & Caching
PostgreSQL, MongoDB, Redis, Flyway
Security
Keycloak (OAuth 2.0 / OpenID Connect / PKCE / JWT)
DevOps & Observability
Docker, Docker Compose, GitHub Actions CI, Zipkin, Micrometer, Prometheus, Grafana


🚀 Quick Start (Local Development)


Prerequisites

• Java 17+ & Maven 3.8+
• Node.js 20+ & npm
• Docker Desktop

1. Start Core Infrastructure

bash
docker compose up -d keycloak postgres mongodb redis kafka zookeeper
Use code with caution.

2. Run Backend Microservices

Start the services in order (each in its own terminal):
bash
# 1. Service Discovery
cd discovery-server && mvn spring-boot:run

# 2. API Gateway
cd api-gateway && mvn spring-boot:run

# 3. Domain Microservices
cd product-service && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
Use code with caution.

3. Launch the Angular Frontend

bash
cd frontend
npm install
npm start
Use code with caution.
Open http://localhost:4200 in your browser, sign in via Keycloak, and place an order!

👤 Author

Suhail Ali
Senior Full Stack Engineer | Java, Spring Boot, Angular/React | Microservices & Payments
📍 Karachi, Pakistan • 📧 suhail.knysys@gmail.com • 📱 +92 315 3566117
🔗 LinkedIn: linkedin.com/in/suhail-ali-bhutto-2655b4414
💻 GitHub: github.com/suhailali123