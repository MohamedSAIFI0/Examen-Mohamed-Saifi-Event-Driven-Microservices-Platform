# OrderFlow — Distributed Event-Driven Microservices Platform
## CQRS, Event Sourcing, Axon Framework, Apache Kafka, Kafka Streams, Keycloak & Angular

**OrderFlow** is a distributed enterprise order management and real-time streaming analytics platform designed with **CQRS (Command Query Responsibility Segregation)**, **Event Sourcing**, **Axon Framework 4.13**, **Apache Kafka**, **Kafka Streams (5-Second Tumbling Window Analytics)**, **Spring Cloud 2026**, **MySQL 8.4/9.x**, **Keycloak 26 IAM**, and a modern **Angular 19** responsive dashboard.

---

## 1. System Architecture & Topology

```
                                 ┌────────────────────────────────────────────────────────┐
                                 │                   Keycloak IAM (:8180)                 │
                                 │       OAuth2 / OpenID Connect / JWT / Roles: ADMIN, USER│
                                 └───────────┬────────────────────────────────┬───────────┘
                                             │ Bearer JWT                     │ Token / PKCE
                                             ▼                                ▼
┌────────────────────────┐      ┌─────────────────────────┐      ┌─────────────────────────┐
│     Angular SPA UI     │─────►│   API Gateway (:8888)   │─────►│ Discovery-Service(:8761)│
│  Dashboard & Live SSE  │      │ Spring Cloud Gateway MVC│      │     Netflix Eureka      │
└────────────────────────┘      └────────────┬────────────┘      └─────────────────────────┘
                                             │
               ┌─────────────────────────────┼─────────────────────────────┐
               ▼                             ▼                             ▼
┌──────────────────────────────┐┌──────────────────────────────┐┌──────────────────────────────┐
│  Customer-Service (:8081)    ││  Inventory-Service (:8082)   ││    Order-Service (:8083)     │
│ - CustomerAggregate          ││ - ProductAggregate           ││ - OrderAggregate             │
│ - CommandGateway / QueryGW   ││ - CategoryAggregate          ││ - OrderManagementSaga        │
│ - MySQL customer_db          ││ - MySQL inventory_db         ││ - OpenFeign Clients          │
└──────────────┬───────────────┘└──────────────┬───────────────┘└──────────────┬───────────────┘
               │                               │                               │
               ├───────────────────────────────┴───────────────────────────────┤
               │ Axon gRPC Protocol (:8124) / Event Store                      │
               ▼                                                               ▼
┌──────────────────────────────┐                                ┌──────────────────────────────┐
│  Axon Server Standalone      │                                │  Kafka Event Bridge          │
│ - Event Store (Source of Truth)                               │ - OrderKafkaEventPublisher   │
│ - Command & Query Dispatcher │                                └──────────────┬───────────────┘
└──────────────────────────────┘                                               │ Topic: 'order-events'
                                                                               ▼
                                                                ┌──────────────────────────────┐
                                                                │  Apache Kafka Broker (:9092) │
                                                                │ - Distributed Log & Streaming│
                                                                └──────────────┬───────────────┘
                                                                               │
                                                                               ▼
                                                                ┌──────────────────────────────┐
                                                                │   Analytics-Service (:8084)  │
                                                                │ - Kafka Streams Topology     │
                                                                │ - 5s Tumbling Window Store   │
                                                                │ - REST & SSE Stream (/live)  │
                                                                └──────────────────────────────┘
```

---

## 2. Port Allocation & Service Directory

| Service | Container Name | Host Port | Description |
| :--- | :--- | :--- | :--- |
| **MySQL Server** | `orderflow-mysql` | `3306` | Multi-tenant schema (`customer_db`, `inventory_db`, `order_db`) |
| **Axon Server** | `orderflow-axonserver` | `8024` (UI), `8124` (gRPC) | Axon Event Store and Command/Query Bus |
| **Apache Zookeeper** | `orderflow-zookeeper` | `2181` | Kafka Cluster Coordinator |
| **Apache Kafka** | `orderflow-kafka` | `9092` (Host), `29092` (Docker) | Event distribution topic `order-events` |
| **Kafka UI** | `orderflow-kafka-ui` | `8090` | Web dashboard for topic message inspection |
| **Keycloak IAM** | `orderflow-keycloak` | `8180` | Centralized Identity Provider (Realm: `orderflow`) |
| **Discovery Service** | `orderflow-discovery-service`| `8761` | Eureka Service Registry |
| **Config Service** | `orderflow-config-service` | `8889` | Centralized Configuration Server |
| **API Gateway** | `orderflow-gateway-service`| `8888` | Reverse Proxy & Routing to microservices |
| **Customer-Service** | `orderflow-customer-service` | `8081` | CQRS Customer Aggregate & Projections |
| **Inventory-Service**| `orderflow-inventory-service`| `8082` | CQRS Product/Category Aggregates & Stock |
| **Order-Service** | `orderflow-order-service` | `8083` | CQRS Order Aggregate, Saga & Kafka Bridge |
| **Analytics-Service**| `orderflow-analytics-service`| `8084` | Kafka Streams 5-Second Tumbling Window Analytics |
| **Frontend Dashboard**| `orderflow-frontend` | `4200` | Angular 19 SPA with Keycloak PKCE & Live SSE |

---

## 3. Security & Keycloak Credentials

The platform is secured with **OAuth2 & OpenID Connect** via Keycloak:
- **Realm:** `orderflow`
- **Frontend Client:** `orderflow-frontend` (Public, PKCE S256, Redirects: `http://localhost:4200/*`)
- **Backend Client:** `orderflow-backend` (Service Accounts enabled)

### Demo Accounts

| Username | Password | Roles | Access Scope |
| :--- | :--- | :--- | :--- |
| `admin` | `admin` | `ADMIN`, `USER` | Full administrative control (Customer commands, Inventory catalog & stock, Order lifecycle, Analytics) |
| `user1` | `user1` | `USER` | Standard customer (Browse catalog, Place new orders, Cancel own orders) |

---

## 4. Quick Start Guide

### Prerequisites
- **Java 21** JDK installed
- **Docker & Docker Compose** installed and running
- **Node.js 22** & **npm 10+** (for frontend development)

### Step 1: Start Infrastructure Containers
```bash
docker-compose up -d mysql axon-server zookeeper kafka kafka-ui keycloak
```
Verify that Keycloak is running at [http://localhost:8180](http://localhost:8180), Axon Server at [http://localhost:8024](http://localhost:8024), and Kafka UI at [http://localhost:8090](http://localhost:8090).

### Step 2: Build the Backend Platform
```bash
# Using the root Maven Wrapper
./mvnw clean package -DskipTests
```

### Step 3: Start Spring Cloud & Microservices
Run the Spring Boot services in dependency order:
```bash
# 1. Discovery & Config
java -jar discovery-service/target/discovery-service-1.0.0-SNAPSHOT.jar
java -jar config-service/target/config-service-1.0.0-SNAPSHOT.jar

# 2. API Gateway
java -jar gateway-service/target/gateway-service-1.0.0-SNAPSHOT.jar

# 3. Domain Microservices
java -jar customer-service/target/customer-service-1.0.0-SNAPSHOT.jar
java -jar inventory-service/target/inventory-service-1.0.0-SNAPSHOT.jar
java -jar order-service/target/order-service-1.0.0-SNAPSHOT.jar
java -jar analytics-service/target/analytics-service-1.0.0-SNAPSHOT.jar
```

### Step 4: Start Frontend Dashboard
```bash
cd frontend
npm install
npm start
```
Navigate to [http://localhost:4200](http://localhost:4200). You will be authenticated through Keycloak OIDC.

### Full Docker Orchestration
Alternatively, build and start all 13 services in Docker:
```bash
docker-compose up --build -d
```

---

## 5. API Testing & Verification Guide

### 1. Authenticate with Keycloak
```bash
export TOKEN=$(curl -s -X POST "http://localhost:8180/realms/orderflow/protocol/openid-connect/token" \
  -d "client_id=orderflow-frontend" \
  -d "username=admin" \
  -d "password=admin" \
  -d "grant_type=password" | jq -r '.access_token')
```

### 2. Customer Management (CQRS)
```bash
# Dispatch CreateCustomerCommand
curl -X POST "http://localhost:8888/api/customers/commands/create" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Acme Global Industries",
    "address": "450 Enterprise Way, Casablanca",
    "email": "contact@acme.com",
    "phone": "+212 522 000 000"
  }'

# Query all customers (Projection)
curl -X GET "http://localhost:8888/api/customers/queries" \
  -H "Authorization: Bearer $TOKEN"
```

### 3. Inventory Management (CQRS)
```bash
# Create Category
curl -X POST "http://localhost:8888/api/inventory/commands/categories/create" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{ "name": "Laptops & Hardware", "description": "High performance computing" }'

# Create Product
curl -X POST "http://localhost:8888/api/inventory/commands/products/create" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "ThinkPad P15 Gen 2",
    "price": 2499.99,
    "quantity": 25,
    "categoryId": "<CATEGORY_ID>"
  }'

# Update Stock
curl -X PUT "http://localhost:8888/api/inventory/commands/products/update-stock" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{ "productId": "<PRODUCT_ID>", "quantityDelta": 10 }'
```

### 4. Order Placement & Distributed Saga
```bash
# Place Order (Triggers OrderManagementSaga -> Customer check -> Stock reservation -> ACTIVATED)
curl -X POST "http://localhost:8888/api/orders/commands/create" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "<CUSTOMER_ID>",
    "deliveryAddress": "123 Technology Park, Rabat",
    "orderLines": [
      {
        "productId": "<PRODUCT_ID>",
        "quantity": 2,
        "unitPrice": 2499.99,
        "discount": 0.0
      }
    ]
  }'

# Inspect Axon Event Sourcing Audit Stream
curl -X GET "http://localhost:8888/api/orders/commands/events/<ORDER_ID>" \
  -H "Authorization: Bearer $TOKEN"
```

### 5. Real-Time Kafka Streams Analytics
```bash
# Query Latest 5-Second Tumbling Window
curl -X GET "http://localhost:8888/api/analytics/latest" \
  -H "Authorization: Bearer $TOKEN"

# Query Historical Tumbling Windows
curl -X GET "http://localhost:8888/api/analytics/history" \
  -H "Authorization: Bearer $TOKEN"

# Subscribe to Live Server-Sent Events (SSE) Stream
curl -N -X GET "http://localhost:8888/api/analytics/live" \
  -H "Accept: text/event-stream"
```

---

## 6. Testing & Quality Assurance

The platform includes comprehensive test suites across all layers:
- **Axon Command Aggregate Tests:** `AggregateTestFixture` validating invariants, zero side-effects, and domain events.
- **Security Tests:** `JwtAuthConverterTest` validating Keycloak realm role extraction into Spring GrantedAuthorities.
- **Kafka Streams Tests:** `OrderAnalyticsTopologyTest` using `TopologyTestDriver` for in-memory stream testing with strict 5-second tumbling window verification.
- **Controller Unit Tests:** MockMvc verifying REST endpoints and SSE stream subscriptions.
- **Frontend Tests:** Angular production build verification (`npm run build`).

Run all test suites across the reactor:
```bash
./mvnw test
```
