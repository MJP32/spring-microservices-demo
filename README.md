#TODO:
add field for pic in products (stores url)
add mysql db
add security and user (RBAC)
service - category - entity by itself (only admin can edit)
validate data before sending in tests
allow 




# Spring Boot Microservices Demo

Two-service learning project: **product-service** owns the product catalog, **order-service** consumes it via Feign with a Resilience4j circuit breaker. H2 in-memory DB per service, full test coverage at four layers, browser-accessible H2 console for inspecting state.

## Prerequisites
- Java 21
- Maven 3.9+

## Build & test

From the project root:

```bash
mvn clean install
```

This compiles both modules and runs all tests.

## Run

Open two terminals.

**Terminal 1 — product-service (port 8081):**
```bash
cd product-service
mvn spring-boot:run
```

**Terminal 2 — order-service (port 8082):**
```bash
cd order-service
mvn spring-boot:run
```

product-service must be running before you POST an order, otherwise the circuit breaker fallback will fire and you'll get HTTP 503.

## H2 console

Each service has its own in-memory DB. Both consoles are enabled.

| Service         | URL                               | JDBC URL                                       | User | Password |
|-----------------|-----------------------------------|------------------------------------------------|------|----------|
| product-service | http://localhost:8081/h2-console  | `jdbc:h2:mem:productdb;DB_CLOSE_DELAY=-1`      | sa   | (empty)  |
| order-service   | http://localhost:8082/h2-console  | `jdbc:h2:mem:ordersdb;DB_CLOSE_DELAY=-1`       | sa   | (empty)  |

After connecting, run `SELECT * FROM PRODUCTS;` or `SELECT * FROM ORDERS;`.

## Happy-path walkthrough

```bash
# 1. List the seeded products
curl -s http://localhost:8081/products | jq

# 2. Place an order for product 1, quantity 2
curl -s -X POST http://localhost:8082/orders \
     -H "Content-Type: application/json" \
     -d '{"productId":1,"quantity":2}' | jq

# 3. List all orders
curl -s http://localhost:8082/orders | jq

# 4. Verify in H2:
#    Open http://localhost:8082/h2-console
#    Connect with the JDBC URL above
#    Run: SELECT * FROM ORDERS;
```

## Failure-path walkthrough (circuit breaker)

```bash
# 1. Stop product-service (Ctrl+C in terminal 1)

# 2. Try to place an order
curl -i -X POST http://localhost:8082/orders \
     -H "Content-Type: application/json" \
     -d '{"productId":1,"quantity":2}'
# Expect: HTTP 503, body explains "Product service unavailable"

# 3. Inspect the circuit breaker state
curl -s http://localhost:8082/actuator/circuitbreakers | jq
curl -s http://localhost:8082/actuator/health | jq
```

## Run tests

```bash
# All tests across both modules
mvn test

# One module
mvn -pl product-service test
mvn -pl order-service  test

# One test class
mvn -pl order-service test -Dtest=ProductClientIntegrationTest
```

## What the tests cover

| Layer             | product-service              | order-service                       |
|-------------------|------------------------------|-------------------------------------|
| Service (Mockito) | `ProductServiceTest`         | `OrderServiceTest`                  |
| Controller        | `ProductControllerTest`      | `OrderControllerTest`               |
| Repository        | `ProductRepositoryTest`      | `OrderRepositoryTest`               |
| Feign + WireMock  | —                            | `ProductClientIntegrationTest`      |

`ProductClientIntegrationTest` is the most interesting one — it boots a real Spring context, points the Feign client at a WireMock server, and verifies both the happy path and the circuit breaker fallback firing on a 500.

## Design notes (talking points for interviews)

- **No shared entity module.** `ProductDto` is duplicated in order-service on purpose. Sharing a JPA entity across services creates a hidden coupling — schema changes in product-service shouldn't ripple into order-service. The DTO is the contract.
- **Snapshot fields on `Order`.** `productName` and `totalPrice` are stored at order time. If product-service later changes the price, historical orders are unaffected. This is a deliberate consistency tradeoff.
- **Foreign key by ID, not `@ManyToOne`.** `Order.productId` is a plain `Long`, not a JPA relationship. Each service owns its data; cross-service references are by ID only.
- **Circuit breaker, not retries.** The fallback throws a 503 immediately rather than hammering a struggling product-service. Retries belong at the edge (e.g., gateway), not on every internal call.
- **Constructor injection everywhere.** No field injection, no `@Autowired` annotations on fields. Makes testing trivial and dependencies explicit.
- **Records for DTOs.** Immutable, concise, serialization-friendly. Entities stay mutable because JPA needs setters.

## Out of scope (next steps)

- **Service discovery** (Eureka/Consul) — currently using a hardcoded URL via `product-service.url`
- **API gateway** (Spring Cloud Gateway) — single entry point, auth, rate limiting
- **Async messaging** (Kafka) — for events like `OrderPlaced` that other services should react to
- **Distributed tracing** (Micrometer Tracing + Zipkin/Tempo) — to follow a request across services
- **Containerization** — Dockerfile per service, docker-compose for local orchestration
