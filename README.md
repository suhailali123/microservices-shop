ðŸ›’ Order Management & Inventory Microservices Platform





An enterprise-grade, event-driven Full-Stack E-Commerce Microservices Platform built with Java 17+, Spring Boot 3, Spring Cloud, Apache Kafka, Keycloak, Redis, Docker, and Angular.
Designed with real-world distributed systems patternsâ€”including the Transactional Outbox Pattern, Saga Choreography & Inventory Compensation, API Gateway Security (OAuth 2.0 / OIDC PKCE), and Distributed Cachingâ€”to prevent overselling, roll back stock automatically on payment failure, and guarantee zero lost events under high concurrency.

ðŸŒŸ Key Highlights for Recruiters & Engineering Teams

â€¢ Production-Grade Distributed Architecture: Six decoupled microservices (Discovery Server, API Gateway, Product, Inventory, Order, Payment, Notification) orchestrated via Spring Cloud Gateway and Netflix Eureka service discovery.
â€¢ Saga Compensation & Fault Tolerance: Automatically restores reserved inventory when payment fails mid-checkout (Status: CANCELLED â€” Payment failed; inventory compensation was initiated) and degrades gracefully with Resilience4j circuit breakers and timeouts.
â€¢ Transactional Outbox Pattern + Apache Kafka: Guarantees atomic PostgreSQL writes and reliable asynchronous event publishing via a dedicated OutboxRelayWorker without dual-write race conditions.
â€¢ Zero-Trust Security (Keycloak OAuth 2.0 / OIDC PKCE): End-to-end JWT authentication and USER / ADMIN role-based access control from the Angular SPA through the API Gateway down to downstream services.
â€¢ High-Concurrency Performance: Sub-millisecond catalog and stock lookups powered by Redis caching alongside PostgreSQL and MongoDB polyglot persistence.
â€¢ Automated CI/CD & Observability: GitHub Actions pipeline builds and tests both backend services and the Angular frontend on every push, backed by Zipkin distributed tracing, Prometheus, and Grafana.

ðŸ“¸ Application & Distributed Systems Previews


End-to-End Order Confirmation (Keycloak PKCE + Saga)	Saga Rollback & Automatic Inventory Compensation


Multi-Item Checkout & Real-Time Cart	Netflix Eureka Service Discovery (All Services UP)


ðŸ—ï¸ System Architecture

Show Code
Download diagram SVG

ðŸ› ï¸ Tech Stack


Layer	Technologies
Backend
Java 17+, Spring Boot 3, Spring Cloud (Gateway, Eureka, Config, OpenFeign), Spring Security, Resilience4j
Frontend
Angular 19, TypeScript, RxJS, HTML5, CSS3
Messaging & Streaming
Apache Kafka, Zookeeper, Transactional Outbox Pattern, Saga Compensation
Databases & Caching
PostgreSQL, MongoDB, Redis
Security
Keycloak (OAuth 2.0 / OpenID Connect / PKCE / JWT)
DevOps & Observability
Docker, Docker Compose, GitHub Actions CI, Zipkin, Micrometer, Prometheus, Grafana


ðŸš€ Quick Start (Local Development)


Prerequisites

â€¢ Java 17+ & Maven 3.8+
â€¢ Node.js 20+ & npm
â€¢ Docker Desktop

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

# 3. Domain & Event Microservices
cd product-service && mvn spring-boot:run
cd inventory-service && mvn spring-boot:run
cd order-service && mvn spring-boot:run
cd payment-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
Use code with caution.

3. Launch the Angular Frontend

bash
cd frontend
npm install
npm start
Use code with caution.
Open http://localhost:4200 in your browser, sign in via Keycloak, and place an order!

ðŸ‘¤ Author

Suhail Ali
Senior Full Stack Engineer | Java, Spring Boot, Angular/React | Microservices & Payments
ðŸ“ Karachi, Pakistan â€¢ ðŸ“§ suhail.knysys@gmail.com
ðŸ”— LinkedIn: linkedin.com/in/suhail-ali-bhutto-2655b4414
ðŸ’» GitHub: github.com/suhailali123
