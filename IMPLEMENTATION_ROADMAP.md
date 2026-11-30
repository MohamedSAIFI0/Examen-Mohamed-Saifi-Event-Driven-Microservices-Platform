# IMPLEMENTATION_ROADMAP.md
# OrderFlow — Phased Implementation Roadmap & Execution Plan

**Author:** Mohamed Saifi (BDCC)  
**System:** OrderFlow Distributed Event-Driven Microservices Platform  
**Compliance Standard:** Strict Incremental Phasing & Disciplined Git Workflow (Minimum 10-Minute Inter-Commit Interval)  

---

## 1. Roadmap Architecture & Execution Principles

To ensure that each component of OrderFlow is thoroughly designed, implemented, tested, and validated, development is partitioned into **12 incremental phases (Phase 0 to Phase 11)**.

### Strict Git Workflow Rules
1. **Coherent Milestones:** Each Git commit corresponds to exactly one completed phase/milestone.
2. **10-Minute Enforced Interval:** After each successful commit, a minimum delay of **10 minutes (600 seconds)** must elapse before executing the next commit.
3. **Traceability:** Every commit is logged in `GIT_PROGRESS.md` with commit hash, timestamp, implemented features, test validation results, and next permitted commit timestamp.
4. **No Broken Commits:** Code must compile cleanly and pass all unit/aggregate tests prior to commit.
5. **No Blind Remote Push:** Pushes to remote repositories occur only upon explicit user instruction.

---

## 2. Phase-by-Phase Detailed Breakdown

### Phase 0 — Repository Analysis, Architecture & Roadmap Documentation
- **Objective:** Deep-dive analysis of reference repositories (`ms-cqrs-event-sourcing-axon` and `tp5-Oauth2-OIDC-Keycloak-mohamed-saifi-bdcc`), design the complete system architecture, establish domain models, and prepare execution roadmap.
- **Key Deliverables:**
  - `REFERENCE_ANALYSIS.md`: comprehensive technical analysis of patterns, dependencies, and configuration.
  - `ARCHITECTURE.md`: technical architecture, Mermaid diagrams, class diagrams, CQRS/ES blueprint, security matrix.
  - `IMPLEMENTATION_ROADMAP.md`: phase-by-phase execution plan.
  - `GIT_PROGRESS.md`: initialized commit and progress audit log.
- **Commit Target:** `docs(arch): complete repository analysis, architecture and phased roadmap for orderflow`
- **Wait Duration:** 10 minutes (600 seconds).

---

### Phase 1 — Project Structure, Root Maven BOM & Infrastructure Foundation
- **Objective:** Initialize the multi-module Maven repository structure for OrderFlow with unified dependency management and Maven wrapper.
- **Tasks:**
  - Create root `pom.xml` with dependency management for Spring Boot, Spring Cloud, Axon Framework, Lombok, SpringDoc OpenAPI.
  - Establish parent POM configuration and module declarations:
    - `discovery-service` (Eureka)
    - `config-service` (Spring Cloud Config)
    - `gateway-service` (Spring Cloud Gateway)
    - `customer-service`
    - `inventory-service`
    - `order-service`
    - `analytics-service`
    - `common-api` (shared commands/events/DTOs interfaces where appropriate)
  - Configure `.gitignore`, `mvnw`, and `.env.example`.
- **Validation:** `mvn clean compile` on root POM verifies dependency resolution and module inheritance.
- **Commit Target:** `chore(build): initialize multi-module maven structure and dependencies`

---

### Phase 2 — Core Infrastructure & Container Deployment (Axon Server, MySQL, Kafka)
- **Objective:** Setup docker-compose infrastructure for local development and integration testing.
- **Tasks:**
  - Configure `docker-compose.yml` for:
    - MySQL 8.x with initialization script creating `customer_db`, `inventory_db`, `order_db`, and granting privileges.
    - Axon Server Standalone (`axoniq/axonserver:latest`) on ports 8024 and 8124.
    - Apache Kafka & Zookeeper (or KRaft) on port 9092.
  - Verify container healthchecks and persistent volumes.
- **Validation:** Containers start up cleanly; databases and message brokers are reachable.
- **Commit Target:** `feat(infra): configure docker-compose for mysql, axon server and kafka`

---

### Phase 3 — Spring Cloud Infrastructure Services (Config Server, Eureka, Gateway)
- **Objective:** Implement the technical microservices infrastructure.
- **Tasks:**
  - **`discovery-service` (Eureka Server, :8761):** `@EnableEurekaServer`, dashboard, self-preservation configuration.
  - **`config-service` (Config Server, :8889):** `@EnableConfigServer`, native/git profile loading configuration files for all microservices.
  - **`gateway-service` (API Gateway, :8888):** Spring Cloud Gateway with route predicates, Eureka client integration, CORS configuration, and path rewrites (`/api/customers/**`, `/api/inventory/**`, `/api/orders/**`, `/api/analytics/**`).
- **Validation:** Gateway routes test requests correctly; Eureka dashboard displays registered services.
- **Commit Target:** `feat(cloud): implement discovery server, config server and api gateway`

---

### Phase 4 — Customer-Service (Full CQRS & Event Sourcing)
- **Objective:** Develop `Customer-Service` with strict separation of Command and Query responsibilities using Axon Framework and MySQL.
- **Tasks:**
  - **Domain Model:** Customer (id, name, address, email, phone).
  - **Command Side:**
    - Commands: `CreateCustomerCommand`, `UpdateCustomerCommand`, `DeactivateCustomerCommand`.
    - Events: `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeactivatedEvent`.
    - Aggregate: `CustomerAggregate` (`@Aggregate`, `@CommandHandler`, `@EventSourcingHandler`).
    - REST Controller: `CustomerCommandController` (`CommandGateway`, `EventStore` reader).
  - **Query Side:**
    - Read Entity: `Customer` (JPA Entity).
    - Repository: `CustomerRepository`.
    - Event Handler: `CustomerEventHandler` updating JPA projection on domain events.
    - Query Handler: `CustomerQueryHandler` (`GetCustomerByIdQuery`, `GetAllCustomersQuery`).
    - REST Controller: `CustomerQueryController` (`QueryGateway`).
- **Validation:** Axon Aggregate unit tests (`AggregateTestFixture`), REST CRUD tests.
- **Commit Target:** `feat(customer): implement complete customer-service with cqrs and event sourcing`

---

### Phase 5 — Inventory-Service (Full CQRS & Event Sourcing)
- **Objective:** Develop `Inventory-Service` managing categories, products, and inventory stock invariants.
- **Tasks:**
  - **Domain Models:**
    - Category: id, name, description.
    - Product: id, name, price, quantity, status (`AVAILABLE`, `OUT_OF_STOCK`, `IN_PRODUCTION`, `DISCONTINUED`).
  - **Business Invariants:** Price > 0, Quantity >= 0, discontinued products non-orderable.
  - **Command Side:**
    - Commands: `CreateCategoryCommand`, `CreateProductCommand`, `UpdateStockCommand`, `ChangeProductStatusCommand`.
    - Events: `CategoryCreatedEvent`, `ProductCreatedEvent`, `StockUpdatedEvent`, `ProductStatusChangedEvent`.
    - Aggregates: `CategoryAggregate`, `ProductAggregate`.
    - REST Controller: `ProductCommandController`, `CategoryCommandController`.
  - **Query Side:**
    - Entities: `Category`, `Product` (JPA with Category relationship).
    - Event Handlers: `ProductEventHandler`, `CategoryEventHandler`.
    - Queries & Handlers: `GetProductByIdQuery`, `GetProductsByCategoryQuery`, `CheckProductAvailabilityQuery`.
    - REST Controllers: `ProductQueryController`, `CategoryQueryController`.
- **Validation:** Axon Aggregate fixture tests validating stock invariants; availability query tests.
- **Commit Target:** `feat(inventory): implement inventory-service with cqrs, stock management and invariants`

---

### Phase 6 — Order-Service (CQRS, Event Sourcing & Distributed Saga)
- **Objective:** Develop `Order-Service` handling order placement, order lines, status transitions, and distributed stock validation.
- **Tasks:**
  - **Domain Models:**
    - Order: id, customerId, orderDate, deliveryDate, deliveryAddress, status (`CREATED`, `ACTIVATED`, `CANCELLED`, `IN_PREPARATION`, `SHIPPED`, `DELIVERED`).
    - OrderLine: id, productId, quantity, unitPrice, discount.
  - **Command Side:**
    - Commands: `CreateOrderCommand`, `AddOrderLineCommand`, `ActivateOrderCommand`, `CancelOrderCommand`, `ShipOrderCommand`, `DeliverOrderCommand`.
    - Events: `OrderCreatedEvent`, `OrderLineAddedEvent`, `OrderActivatedEvent`, `OrderCancelledEvent`, `OrderShippedEvent`, `OrderDeliveredEvent`.
    - Aggregate: `OrderAggregate`.
  - **Distributed Workflow / Saga:**
    - `OrderManagementSaga`: on `OrderCreatedEvent`, verify customer existence, call inventory service to check availability and reserve stock.
    - Apply `OrderActivatedEvent` on success or `OrderCancelledEvent` on failure with compensation.
  - **Query Side:**
    - Entities: `Order`, `OrderLine` (JPA).
    - Event Handlers & Queries: `GetOrderByIdQuery`, `GetOrdersByCustomerQuery`, `GetAllOrdersQuery`.
- **Validation:** Saga integration test; order status transition tests.
- **Commit Target:** `feat(order): implement order-service aggregate, query projections and order saga`

---

### Phase 7 — Kafka Event Bridge & Real-Time Analytics-Service
- **Objective:** Bridge Axon domain events to Apache Kafka and build real-time stream analytics using Kafka Streams.
- **Tasks:**
  - **Kafka Event Publisher in `Order-Service`:**
    - Listen for Axon domain events (`OrderActivatedEvent`) and publish `OrderEventDTO` to Kafka topic `order-events`.
  - **`analytics-service` Implementation:**
    - Kafka Streams topology definition.
    - Tumbling window of **5 seconds** (`TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5))`).
    - Aggregate: running count of orders and running sum of total order amount.
    - Interactive Query service exposing `ReadOnlyWindowStore`.
    - REST endpoint: `GET /api/analytics/latest` and SSE stream `GET /api/analytics/live`.
- **Validation:** Kafka Streams topology test (`TopologyTestDriver`); verification of 5-second tumbling window aggregations.
- **Commit Target:** `feat(analytics): implement kafka event bridge and kafka streams 5-second tumbling window analytics`

---

### Phase 8 — Keycloak Security & OAuth2 / OIDC Integration
- **Objective:** Secure the entire microservices ecosystem using Keycloak.
- **Tasks:**
  - Configure Keycloak realm `orderflow`:
    - Clients: `orderflow-frontend` (public, PKCE), `orderflow-backend` (bearer-only).
    - Realm Roles: `ADMIN`, `USER`.
    - Demo users: `admin` (`ADMIN`, `USER`), `user1` (`USER`).
  - Configure `JwtAuthConverter` in all business microservices (`customer`, `inventory`, `order`, `analytics`).
  - Configure `SecurityConfig` with stateless JWT resource server and `@EnableMethodSecurity`.
  - Configure `FeignInterceptor` for inter-service token forwarding.
  - Secure Gateway with route filters or JWT relay.
- **Validation:** Verify 401 Unauthorized without token, 403 Forbidden for unauthorized role, 200 OK with valid role.
- **Commit Target:** `feat(security): configure keycloak realm, jwt resource servers and rbac security`

---

### Phase 9 — Frontend Development (Responsive Dashboard & Keycloak OIDC)
- **Objective:** Build a responsive, user-friendly frontend dashboard (Angular or React with TypeScript) connected to Keycloak and the API Gateway.
- **Tasks:**
  - Authentication: Keycloak JS / Keycloak Angular with PKCE, `check-sso`, and route guards.
  - Core Views:
    1. **Dashboard:** KPI summary (Total customers, products, orders, revenue), recent orders, stock alerts.
    2. **Customers:** List, add customer, edit, view details.
    3. **Products & Categories:** Catalog view, filter by category, stock management, status indicators.
    4. **Orders:** Create order with multi-line items, order history, cancel, status stepper (Created -> Activated -> In Preparation -> Shipped -> Delivered).
    5. **Order Details:** Breakdown of order lines, pricing, delivery address, status log.
    6. **Real-Time Analytics:** Live 5-second tumbling window chart (orders count & revenue trend).
    7. **User Profile:** Logged-in user information and roles from Keycloak token.
- **Validation:** Responsive UI rendering; end-to-end authentication and API interaction.
- **Commit Target:** `feat(frontend): develop responsive dashboard with keycloak oidc and live analytics`

---

### Phase 10 — Complete Docker Compose Integration & End-to-End Orchestration
- **Objective:** Assemble all services into a unified, reproducible Docker Compose deployment.
- **Tasks:**
  - Create multi-stage `Dockerfile` for each microservice (`customer`, `inventory`, `order`, `analytics`, `gateway`, `eureka`, `config`, `frontend`).
  - Assemble comprehensive `docker-compose.yml` orchestrating MySQL, Axon Server, Kafka, Keycloak, Spring Cloud services, business services, and frontend.
  - Provide `docker-compose.override.yml`, `.env.example`, and database initialization scripts.
  - Write detailed `README.md` with complete startup and verification instructions.
- **Validation:** `docker-compose up` launches all services in healthy state; end-to-end healthcheck passes.
- **Commit Target:** `feat(docker): assemble full docker-compose orchestration and deployment guides`

---

### Phase 11 — End-to-End Testing, Audit & Final Verification
- **Objective:** Perform end-to-end integration testing, business invariant auditing, compensation workflow tests, and final polish.
- **Tasks:**
  - Automated integration tests verifying complete order lifecycle.
  - Invariant validation (negative stock rejection, discontinued product guard).
  - Saga compensation test (order cancellation on insufficient inventory).
  - Kafka Streams aggregation verification.
  - Security audit: role isolation between `USER` and `ADMIN`.
- **Validation:** 100% test pass rate across all modules.
- **Commit Target:** `test(e2e): execute full-system verification, invariant tests and final documentation audit`
