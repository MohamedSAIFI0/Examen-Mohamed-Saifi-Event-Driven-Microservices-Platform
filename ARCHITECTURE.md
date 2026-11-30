# ARCHITECTURE.md
# OrderFlow — Technical Architecture & Detailed Design Document

**System Name:** OrderFlow  
**Pattern:** Event-Driven Microservices with CQRS, Event Sourcing, Axon Framework, Kafka & Keycloak  
**Author:** Mohamed Saifi (BDCC)  
**Academic Context:** ENSET Mohammedia / UH2C — Distributed Systems Examination  

---

## 1. System Overview & Architectural Paradigm

OrderFlow is a distributed, event-driven e-commerce and order processing platform designed around the principles of **Command Query Responsibility Segregation (CQRS)** and **Event Sourcing (ES)**.

The platform guarantees:
- **Auditable State Transitions:** Every state mutation is captured as an immutable domain event stored in Axon Server.
- **Optimized Read Performance:** Independent read-side projections are updated asynchronously from events and stored in dedicated relational databases.
- **High Scalability & Loose Coupling:** Services communicate through decoupled commands and events rather than synchronous database locking.
- **Real-Time Data Streaming:** Real-time analytics computed over continuous data streams using Apache Kafka and Kafka Streams with fixed tumbling time windows.
- **Enterprise-Grade Zero-Trust Security:** Centralized identity management via Keycloak, OAuth2, and OpenID Connect (OIDC) with fine-grained Role-Based Access Control (RBAC).

---

## 2. High-Level Technical Architecture

```mermaid
flowchart TD
    subgraph Client_Layer ["Client Layer"]
        SPA["Frontend Application (Angular / Bootstrap)<br/>Port 4200 (PKCE Flow)"]
    end

    subgraph Security_Identity ["Identity & Access Management"]
        KC["Keycloak Server<br/>Port 8180 (Realm: orderflow)"]
    end

    subgraph Edge_Routing ["Edge & Infrastructure Services"]
        GW["API Gateway (Spring Cloud Gateway)<br/>Port 8888 (JWT Validation & Token Relay)"]
        EUREKA["Eureka Discovery Server<br/>Port 8761"]
        CONFIG["Spring Cloud Config Server<br/>Port 8889"]
    end

    subgraph Core_Microservices ["Business Microservices (CQRS & Event Sourcing)"]
        subgraph CS ["Customer-Service :8081"]
            CS_CMD["Command Side (Axon)"]
            CS_QRY["Query Side (JPA)"]
            CS_DB[("MySQL: customer_db")]
        end

        subgraph IS ["Inventory-Service :8082"]
            IS_CMD["Command Side (Axon)"]
            IS_QRY["Query Side (JPA)"]
            IS_DB[("MySQL: inventory_db")]
        end

        subgraph OS ["Order-Service :8083"]
            OS_CMD["Command Side (Axon)"]
            OS_SAGA["Order Saga Orchestrator"]
            OS_QRY["Query Side (JPA)"]
            OS_DB[("MySQL: order_db")]
            OS_KAFKA_PUB["Kafka Event Publisher"]
        end
    end

    subgraph Event_Infrastructure ["Event Infrastructure"]
        AXON["Axon Server (Event Store & Command Bus)<br/>Ports 8024 (UI) / 8124 (gRPC)"]
        KAFKA["Apache Kafka Broker<br/>Port 9092 (Topic: order-events)"]
    end

    subgraph Analytics_Layer ["Stream Processing & Analytics"]
        ANALYTICS["Analytics-Service (Kafka Streams)<br/>Port 8084 (5-second Tumbling Window)"]
    end

    %% Client Interactions
    SPA -->|1. Authenticate with PKCE| KC
    SPA -->|2. API Requests + Bearer JWT| GW

    %% Edge Routing
    GW -->|Route: /api/customers/**| CS
    GW -->|Route: /api/inventory/**| IS
    GW -->|Route: /api/orders/**| OS
    GW -->|Route: /api/analytics/**| ANALYTICS

    %% Infrastructure Registration
    CS -.->|Register| EUREKA
    IS -.->|Register| EUREKA
    OS -.->|Register| EUREKA
    ANALYTICS -.->|Register| EUREKA
    GW -.->|Locate Services| EUREKA

    %% Centralized Configuration
    CS -.->|Fetch Config| CONFIG
    IS -.->|Fetch Config| CONFIG
    OS -.->|Fetch Config| CONFIG
    ANALYTICS -.->|Fetch Config| CONFIG

    %% Axon Event Sourcing
    CS_CMD <-->|Commands & Domain Events| AXON
    IS_CMD <-->|Commands & Domain Events| AXON
    OS_CMD <-->|Commands & Domain Events| AXON
    AXON -.->|Event Replay & Updates| CS_QRY
    AXON -.->|Event Replay & Updates| IS_QRY
    AXON -.->|Event Replay & Updates| OS_QRY

    %% Databases
    CS_QRY --> CS_DB
    IS_QRY --> IS_DB
    OS_QRY --> OS_DB

    %% Distributed Saga
    OS_SAGA -.->|Check Stock Command / Feign| IS
    OS_SAGA -.->|Verify Customer / Feign| CS

    %% Kafka Distribution & Streams
    OS_KAFKA_PUB -->|Publish Order Events| KAFKA
    KAFKA -->|Consume & Stream Analytics| ANALYTICS
```

---

## 3. Global Domain Class Diagram

The domain model conforms strictly to the exam specification and domain blueprint:

```mermaid
classDiagram
    direction TB

    class Customer {
        +Long id
        +String name
        +String address
        +String email
        +String phone
    }

    class Category {
        +Long id
        +String name
        +String description
    }

    class Product {
        +Long id
        +String name
        +Double price
        +Integer quantity
        +ProductStatus status
        +Long categoryId
    }

    class ProductStatus {
        <<enumeration>>
        AVAILABLE
        OUT_OF_STOCK
        IN_PRODUCTION
        DISCONTINUED
    }

    class Order {
        +Long id
        +Long customerId
        +Date orderDate
        +Date deliveryDate
        +String deliveryAddress
        +OrderStatus status
    }

    class OrderStatus {
        <<enumeration>>
        CREATED
        ACTIVATED
        CANCELLED
        IN_PREPARATION
        SHIPPED
        DELIVERED
    }

    class OrderLine {
        +Long id
        +Long productId
        +Integer quantity
        +Double unitPrice
        +Double discount
    }

    Customer "1" --> "*" Order : places
    Category "1" --> "*" Product : contains
    Product "1" --> "*" OrderLine : referenced by
    Order "1" *-- "1..*" OrderLine : contains
    Product --> ProductStatus : has
    Order --> OrderStatus : has
```

---

## 4. Microservices Decomposition & Bounded Contexts

| Microservice | Bounded Context | Responsibilities | Storage & Infrastructure | Port |
| :--- | :--- | :--- | :--- | :--- |
| **`customer-service`** | Customer Management | Customer lifecycle: registration, profile update, deactivation, queries. | MySQL (`customer_db`) + Axon Server | `8081` |
| **`inventory-service`** | Product Catalog & Stock | Category and product management, stock reservations, availability checking. | MySQL (`inventory_db`) + Axon Server | `8082` |
| **`order-service`** | Order Processing & Fulfillment | Order creation, item management, lifecycle states, distributed Saga orchestration, Kafka publishing. | MySQL (`order_db`) + Axon Server + Kafka | `8083` |
| **`analytics-service`** | Real-Time Telemetry | Consuming `order-events` via Kafka Streams; 5s tumbling window aggregations. | In-memory RocksDB state store + REST/SSE | `8084` |
| **`api-gateway`** | Edge & Security Router | Centralized entry point, reverse proxy, route predicates, CORS, JWT relay. | Spring Cloud Gateway | `8888` |
| **`eureka-server`** | Service Discovery | Microservice registry, dynamic instance resolution, heartbeat monitoring. | Netflix Eureka | `8761` |
| **`config-server`** | Configuration Management | Externalized git/native properties repository for microservices. | Spring Cloud Config | `8889` |
| **`keycloak`** | Identity Provider (IdP) | Authentication server, user directory, JWT issuer, OAuth2/OIDC provider. | H2 / PostgreSQL / MySQL | `8180` |

---

## 5. CQRS & Event Sourcing Architecture Blueprint

Following the verified patterns in `ms-cqrs-event-sourcing-axon`, each business microservice (`Customer-Service`, `Inventory-Service`, `Order-Service`) is partitioned into two physically decoupled subsystems within its Maven module:

```
[REST Controller]
       │
       ├─► [Write Side: POST/PUT/DELETE]
       │         │
       │   [CommandGateway]
       │         │
       │         ▼
       │   [Aggregate Root (@Aggregate)]
       │         ├─► @CommandHandler: Validates invariants & emits events
       │         └─► @EventSourcingHandler: Mutates in-memory aggregate state
       │                   │
       │                   ▼
       │           [Axon Server Event Store]
       │                   │
       │                   ▼ (Asynchronous Event Distribution)
       │           [Projection Event Handlers (@EventHandler)]
       │                   │
       │                   ▼
       │           [MySQL Read Database (JPA Repositories)]
       │
       └─► [Read Side: GET]
                 │
           [QueryGateway]
                 │
                 ▼
           [Query Handlers (@QueryHandler)]
                 │
                 ▼
           [MySQL Read Database]
```

### 5.1 Naming & Design Conventions
- **Commands (Imperative Intent):**
  - `CreateCustomerCommand`, `UpdateCustomerCommand`, `DeactivateCustomerCommand`
  - `CreateCategoryCommand`, `CreateProductCommand`, `UpdateProductStockCommand`, `ChangeProductStatusCommand`
  - `CreateOrderCommand`, `AddOrderLineCommand`, `ActivateOrderCommand`, `CancelOrderCommand`, `ShipOrderCommand`, `DeliverOrderCommand`
- **Domain Events (Immutable Historical Facts):**
  - `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeactivatedEvent`
  - `CategoryCreatedEvent`, `ProductCreatedEvent`, `ProductStockUpdatedEvent`, `ProductStatusChangedEvent`
  - `OrderCreatedEvent`, `OrderLineAddedEvent`, `OrderActivatedEvent`, `OrderCancelledEvent`, `OrderShippedEvent`, `OrderDeliveredEvent`
- **Queries (Declarative Data Retrieval):**
  - `GetCustomerByIdQuery`, `GetAllCustomersQuery`
  - `GetProductByIdQuery`, `GetProductsByCategoryQuery`, `GetAllProductsQuery`, `CheckProductAvailabilityQuery`
  - `GetOrderByIdQuery`, `GetOrdersByCustomerQuery`, `GetAllOrdersQuery`

---

## 6. Distributed Workflow & Saga Management

Placing an order spans three microservices:
1. Verify that the `customerId` exists in `Customer-Service`.
2. Verify that each `productId` in the order has sufficient stock in `Inventory-Service` and is in `AVAILABLE` status.
3. Reserve the requested stock in `Inventory-Service`.
4. If validations pass, transition Order status to `ACTIVATED`.
5. If stock is insufficient or customer does not exist, trigger compensating actions: transition Order status to `CANCELLED` and release any partially reserved stock.

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant GW as API Gateway
    participant OS as Order-Service (Saga)
    participant CS as Customer-Service
    participant IS as Inventory-Service
    participant AXON as Axon Server
    participant KAFKA as Kafka (order-events)

    Client->>GW: POST /api/orders (CreateOrderCommand)
    GW->>OS: Forward Command
    OS->>AXON: Apply OrderCreatedEvent (Status: CREATED)
    OS->>CS: Verify Customer Exists (GET /api/customers/{id})
    alt Customer Not Found
        OS->>AXON: Apply OrderCancelledEvent (Reason: Invalid Customer)
    else Customer Valid
        OS->>IS: Check Availability & Reserve Stock (POST /api/inventory/reserve)
        alt Stock Insufficient or Discontinued
            OS->>AXON: Apply OrderCancelledEvent (Reason: Insufficient Stock)
        else Stock Reserved Successfully
            OS->>AXON: Apply OrderActivatedEvent (Status: ACTIVATED)
            OS->>KAFKA: Publish OrderActivatedEvent to topic 'order-events'
        end
    end
    OS-->>Client: Return Order Status
```

---

## 7. Kafka & Real-Time Analytics Pipeline

### 7.1 Event Distribution Bridge
- Axon Server manages the Event Store for internal consistency and event replay.
- An Axon Event Handler in `Order-Service` (`OrderKafkaEventPublisher`) intercepts confirmed domain events (`OrderCreatedEvent`, `OrderActivatedEvent`, `OrderCancelledEvent`) and publishes a standardized, self-contained JSON payload to Apache Kafka on topic `order-events`.

### 7.2 Kafka Streams Topology in `Analytics-Service`
- **Source Topic:** `order-events`
- **Filter:** Retain only valid orders (`OrderActivatedEvent` or confirmed orders).
- **Keying:** Group by common window key or category.
- **Windowing:** Tumbling time window of **exactly 5 seconds** (`TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5))`).
- **Aggregation:**
  - `orderCount`: running count of orders placed in the 5-second interval.
  - `totalOrderAmount`: cumulative sum of `(unitPrice * quantity * (1 - discount))` in the 5-second interval.
- **Storage:** Materialized `ReadOnlyWindowStore` (RocksDB state store) enabling queryable REST endpoints:
  - `GET /api/analytics/latest`: retrieves the most recent 5-second window metrics.
  - `GET /api/analytics/stream`: Server-Sent Events (SSE) broadcasting real-time window updates directly to the frontend dashboard.

```mermaid
flowchart LR
    K_TOPIC["Kafka Topic:<br/>'order-events'"] --> FILTER["Filter:<br/>Status == ACTIVATED"]
    FILTER --> SELECT_KEY["Select Key:<br/>'ALL_ORDERS'"]
    SELECT_KEY --> WINDOW["Tumbling Window:<br/>5 Seconds Duration"]
    WINDOW --> AGGREGATE["Aggregate:<br/>1. Count(orders)<br/>2. Sum(amount)"]
    AGGREGATE --> STATE_STORE[("Windowed State Store<br/>(RocksDB)")]
    STATE_STORE --> REST_API["REST / SSE Controller<br/>(:8084)"]
    REST_API --> UI_DASHBOARD["Frontend Real-time Chart"]
```

---

## 8. Security Architecture (Keycloak, OAuth2, OIDC)

### 8.1 Keycloak Realm Configuration
- **Realm Name:** `orderflow`
- **Frontend Client:** `orderflow-frontend` (Public Client, Authorization Code Flow with PKCE, Valid Redirect URIs: `http://localhost:4200/*`, Web Origins: `http://localhost:4200`).
- **Backend Services:** OAuth2 Resource Servers validating signed JWTs against Keycloak JWKS endpoint (`http://keycloak:8180/realms/orderflow/protocol/openid-connect/certs`).
- **Realm Roles:**
  - `ADMIN`: Full management permissions (Customers, Inventory, Orders, Analytics).
  - `USER`: Customer-level permissions (View catalog, Place orders, View own orders).

### 8.2 Endpoint Authorization Matrix

| Endpoint Pattern | Method | Permitted Roles | Description |
| :--- | :--- | :--- | :--- |
| `/api/customers/**` | GET | `ADMIN`, `USER` | Read customer profiles |
| `/api/customers/**` | POST, PUT, DELETE | `ADMIN` | Manage customer records |
| `/api/inventory/products/**` | GET | `ADMIN`, `USER` | Browse available catalog |
| `/api/inventory/**` | POST, PUT | `ADMIN` | Manage products, categories & stock |
| `/api/orders/**` | POST | `USER`, `ADMIN` | Submit new orders |
| `/api/orders/customer/{id}` | GET | `USER` (own), `ADMIN` | Retrieve user order history |
| `/api/orders/**` | GET | `ADMIN` | View all platform orders |
| `/api/analytics/**` | GET | `ADMIN` | Access real-time analytics & KPIs |

---

## 9. Network Topology & Port Allocation

| Component | Container Name | Host Port | Internal Port | Protocol |
| :--- | :--- | :--- | :--- | :--- |
| **MySQL (All Databases)** | `orderflow-mysql` | `3306` | `3306` | TCP / JDBC |
| **Axon Server** | `orderflow-axonserver` | `8024` (UI), `8124` (gRPC) | `8024`, `8124` | HTTP / gRPC |
| **Zookeeper / Kafka** | `orderflow-kafka` | `9092` | `9092` | PLAINTEXT |
| **Keycloak** | `orderflow-keycloak` | `8180` | `8080` | HTTP |
| **Config Server** | `orderflow-config-server` | `8889` | `8889` | HTTP |
| **Eureka Server** | `orderflow-eureka` | `8761` | `8761` | HTTP |
| **API Gateway** | `orderflow-gateway` | `8888` | `8888` | HTTP |
| **Customer-Service** | `orderflow-customer-service` | `8081` | `8081` | HTTP |
| **Inventory-Service** | `orderflow-inventory-service` | `8082` | `8082` | HTTP |
| **Order-Service** | `orderflow-order-service` | `8083` | `8083` | HTTP |
| **Analytics-Service** | `orderflow-analytics-service` | `8084` | `8084` | HTTP |
| **Frontend Angular** | `orderflow-frontend` | `4200` | `80` / `4200` | HTTP |
