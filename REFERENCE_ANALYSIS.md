# REFERENCE_ANALYSIS.md
# Analysis of Reference Repositories for OrderFlow Platform

**Author:** Mohamed Saifi (BDCC)  
**Project:** OrderFlow — Event-Driven Microservices Platform with CQRS, Event Sourcing, Axon, Kafka & Keycloak  
**Date:** November 2026  

---

## Executive Summary

The **OrderFlow** distributed platform combines CQRS and Event Sourcing via Axon Framework, asynchronous event streaming with Apache Kafka / Kafka Streams, centralized OAuth2 / OpenID Connect security with Keycloak, Spring Cloud service discovery and routing, and a modern frontend dashboard.

To ensure architectural consistency and reuse proven design patterns, an in-depth analysis of two reference repositories was conducted:
1. **Repository 1 (`ms-cqrs-event-sourcing-axon`)**: Demonstrates CQRS and Event Sourcing using Axon Framework, Axon Server, PostgreSQL, Spring Boot, SpringDoc OpenAPI, and Project Reactor.
2. **Repository 2 (`tp5-Oauth2-OIDC-Keycloak-mohamed-saifi-bdcc`)**: Demonstrates a microservices security architecture using Keycloak (OAuth2/OIDC), Spring Security OAuth2 Resource Server with JWT, OpenFeign inter-service authentication propagation, and an Angular frontend with `keycloak-angular`.

---

## 1. Deep Analysis of Repository 1: `ms-cqrs-event-sourcing-axon`

### 1.1 Overview & Technology Stack
- **Artifact:** `saifi.net:ms-cqrs-event-sourcing-axon:0.0.1-SNAPSHOT`
- **Java Version:** 21
- **Core Frameworks:**
  - `org.axonframework:axon-spring-boot-starter:4.13.2`
  - `org.axonframework:axon-test:4.13.2`
  - `org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.0`
  - `io.projectreactor:reactor-core`
  - `org.springframework.boot:spring-boot-starter-data-jpa`
  - `org.springframework.boot:spring-boot-starter-webmvc`
  - `org.postgresql:postgresql` / `com.h2database:h2`
  - `org.projectlombok:lombok`

### 1.2 Package Architecture
The codebase strictly separates Command and Query concerns under `saifi.net.mscqrseventsourcingaxon`:
```
saifi.net.mscqrseventsourcingaxon/
├── commands/
│   ├── aggregates/      # AccountAggregate (Axon Aggregate root)
│   ├── commands/        # AddAccountCommand, CreditAccountCommand, DebitAccountCommand, UpdateAccountStatusCommand
│   ├── controllers/     # AccountCommandController (REST entrypoint -> CommandGateway)
│   └── dto/             # AddNewAccountRequestDTO, CreditAccountRequestDTO, DebitAccountRequestDTO, UpdateAccountStatusRequestDTO
├── common/
│   ├── enums/           # AccountStatus (CREATED, ACTIVATED, SUSPENDED, BLOCKED)
│   └── events/          # BaseEvent, AccountCreatedEvent, AccountActivatedEvent, AccountCreditedEvent, AccountDebitedEvent, AccountStatusUpdatedEvent
└── query/
    ├── controllers/     # AccountQueryController (REST entrypoint -> QueryGateway)
    ├── dto/             # AccountStatementResponseDTO
    ├── entities/        # Account, AccountOperation (JPA read models)
    ├── enums/           # OperationType (DEBIT, CREDIT)
    ├── handlers/        # AccountEventHandler (@EventHandler), AccountQueryHandler (@QueryHandler)
    ├── queries/         # GetAccountStatementQuery, GetAllAccountsQuery, WatchEventQuery (SubscriptionQuery)
    └── repositories/    # AccountRepository, AccountOperationRepository (Spring Data JPA)
```

### 1.3 Key Implementation Patterns Identified

#### A. Command Side & Aggregates
- **Aggregate Annotation:** `@Aggregate`, `@Slf4j`, `@Getter` on `AccountAggregate`.
- **Identity:** `@AggregateIdentifier private String accountId;`.
- **Zero-arg constructor:** Required by Axon for recreating state from event history.
- **Creation Decision Function:**
  ```java
  @CommandHandler
  public AccountAggregate(AddAccountCommand command) {
      if (command.getInitialBalance() <= 0) {
          throw new IllegalArgumentException("Balance must be positive");
      }
      AggregateLifecycle.apply(new AccountCreatedEvent(command.getId(), command.getInitialBalance(), AccountStatus.CREATED, command.getCurrency()));
      AggregateLifecycle.apply(new AccountActivatedEvent(command.getId(), AccountStatus.ACTIVATED));
  }
  ```
- **State Evolution Function:**
  ```java
  @EventSourcingHandler
  public void on(AccountCreatedEvent event) {
      this.accountId = event.getAccountId();
      this.balance = event.getInitialBalance();
      this.status = event.getStatus();
  }
  ```
- **Business Method Decision & Evolution:**
  - Validates aggregate invariants (e.g., account must be `ACTIVATED`, balance >= amount).
  - Emits event via `AggregateLifecycle.apply(...)`.
  - Mutates aggregate state only in corresponding `@EventSourcingHandler`.

#### B. Command Gateway & Event Store Inspection
- In `AccountCommandController`:
  ```java
  @PostMapping("/account/add")
  public CompletableFuture<String> addNewAccount(@RequestBody AddNewAccountRequestDTO request) {
      return commandGateway.send(new AddAccountCommand(UUID.randomUUID().toString(), request.initialBalance(), request.currency()));
  }
  ```
- Direct Event Store query exposed for auditing and event sourcing debugging:
  ```java
  @GetMapping("/events/{accountId}")
  public Stream<?> getEvents(@PathVariable String accountId) {
      return eventStore.readEvents(accountId).asStream();
  }
  ```

#### C. Query Side Projections & Reactive Streaming
- **Projection Updates:** `AccountEventHandler` listens to domain events using `@EventHandler` and updates the JPA repository (`AccountRepository`, `AccountOperationRepository`).
- **Reactive Streaming (`QueryUpdateEmitter`):**
  - When debit/credit operations occur, `queryUpdateEmitter.emit(WatchEventQuery.class, ...)` sends live updates to client subscriptions.
  - In `AccountQueryController`: `queryGateway.subscriptionQuery(...)` returns a reactive `Flux<AccountOperation>` for real-time frontend streaming.

#### D. Axon Serialization & Persistence Configuration
- In `application.properties`:
  ```properties
  axon.serializer.general=jackson
  axon.serializer.events=jackson
  axon.serializer.messages=xstream
  axon.axonserver.servers=localhost:8124
  ```
- In `docker-compose.yml`:
  - `axoniq/axonserver:latest` with `AXONIQ_AXONSERVER_STANDALONE=TRUE`, exposing ports `8024` (HTTP dashboard) and `8124` (gRPC messaging).

### 1.4 Lessons Learned & Required Adaptations for OrderFlow
1. **Database Dialect:** The reference repository used PostgreSQL (`jdbc:postgresql://localhost:5432/es-accounts_db`). OrderFlow's specification explicitly mandates **MySQL** with a dedicated database per service (`customer_db`, `inventory_db`, `order_db`).
2. **Multi-Service Distribution:** The reference repository is a single monolith with CQRS. OrderFlow requires multiple decoupled microservices (`Customer-Service`, `Inventory-Service`, `Order-Service`, `Analytics-Service`).
3. **Cross-Service Workflows & Sagas:** The reference repository did not require distributed transactions. For OrderFlow, placing an order requires verifying customer existence and stock availability across bounded contexts. An Axon `@Saga` or orchestrated compensating workflow must be introduced.
4. **Bridge to Kafka:** Axon handles Event Sourcing and the Command Bus via Axon Server. A dedicated Kafka event publisher must listen to Axon events and forward order events to the Kafka broker for downstream stream processing.

---

## 2. Deep Analysis of Repository 2: `tp5-Oauth2-OIDC-Keycloak-mohamed-saifi-bdcc`

### 2.1 Overview & Architecture
- **Artifact:** Multi-module project containing:
  - `inventory-service` (Port 8087 / 8082 in production)
  - `order-service` (Port 8088 / 8083 in production)
  - `frontend-angular` (Port 4200)
- **Keycloak Server:** Standalone / Docker container on port `8180` (realm: `enset-bdcc-realme`).

### 2.2 Security Architecture & Patterns Identified

#### A. Custom `JwtAuthConverter`
Keycloak encodes user roles in a nested JSON claim inside the JWT token (`realm_access.roles` and `resource_access.{client}.roles`). Spring Security by default only reads the `scope` claim. The custom converter extracts the realm roles and maps them to `SimpleGrantedAuthority`:
```java
@Component
public class JwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = Stream.concat(
                jwtGrantedAuthoritiesConverter.convert(jwt).stream(),
                extractResourceRoles(jwt).stream()
        ).collect(Collectors.toSet());

        return new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username"));
    }

    private Collection<GrantedAuthority> extractResourceRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess == null || realmAccess.get("roles") == null) {
            return Set.of();
        }
        Collection<String> roles = (Collection<String>) realmAccess.get("roles");
        return roles.stream().map(SimpleGrantedAuthority::new).collect(Collectors.toSet());
    }
}
```

#### B. Spring Security Resource Server Configuration
```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .headers(h -> h.frameOptions(fo -> fo.disable()))
                .authorizeHttpRequests(ar -> ar
                        .requestMatchers("/h2-console/**", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o2 -> o2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthConverter)))
                .build();
    }
}
```

#### C. Inter-Service Token Relay via OpenFeign Interceptor
When `order-service` calls `inventory-service`, the user's incoming JWT Bearer token must be forwarded transparently:
```java
@Component
public class FeignInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate requestTemplate) {
        SecurityContext context = SecurityContextHolder.getContext();
        Authentication authentication = context.getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthenticationToken) {
            String jwtAccessToken = jwtAuthenticationToken.getToken().getTokenValue();
            requestTemplate.header("Authorization", "Bearer " + jwtAccessToken);
        }
    }
}
```

#### D. Angular Frontend Keycloak Integration
- Utilizes `keycloak-angular` and `keycloak-js`.
- Configures `APP_INITIALIZER` to initialize the OIDC session on startup with `check-sso` and PKCE.
- Employs an `AuthGuard` extending `KeycloakAuthGuard` to verify user authentication and required roles before route activation.

### 2.3 Lessons Learned & Required Adaptations for OrderFlow
1. **Realm & Client Specification:** OrderFlow requires realm `orderflow`, with explicit roles `ADMIN` and `USER`.
2. **Spring Cloud Gateway Security:** In OrderFlow, client traffic flows through the API Gateway. The Gateway will either validate the JWT or relay it directly to downstream services using TokenRelay.
3. **No Hardcoded URLs:** Configuration URLs (Keycloak, Eureka, Config Server) must be externalized to environment variables and Spring Cloud Config Server rather than hardcoded in `application.properties`.
4. **Service-to-Service Fallback:** In an event-driven architecture, business coupling via synchronous OpenFeign should be minimized. Feign is reserved for read queries or synchronous checks where appropriate, while write operations rely on asynchronous event sourcing and Sagas.

---

## 3. Technology Synthesis & Version Compatibility Matrix

To avoid dependency clashes between Spring Boot, Spring Cloud, Axon Framework, and Java 21, the following verified version alignment is established:

| Component | Selected Version | Rationale & Compatibility |
| :--- | :--- | :--- |
| **Java** | 21 (LTS) | Baseline specified in user prompt and verified on host environment. |
| **Spring Boot** | 3.4.2 (or 3.3.x) | Robust production LTS baseline compatible with Spring Cloud 2024.x and Axon 4.10+. |
| **Spring Cloud** | 2024.0.0 | Compatible with Spring Boot 3.4.x (Gateway, Eureka, Config, OpenFeign). |
| **Axon Framework** | 4.13.2 | Matches Reference Repository 1 (`axon-spring-boot-starter`). |
| **Axon Server** | 2024.x / latest | Standalone mode via Docker (`axoniq/axonserver:latest`). |
| **Apache Kafka** | 3.7.x / 3.8.x | Bitnami or Confluent image with Kafka Streams compatibility. |
| **Keycloak** | 26.x | Compatible with Reference Repository 2 (`quay.io/keycloak/keycloak:26.1`). |
| **MySQL** | 8.4 LTS / 8.0 | Separate database schemas per microservice. |
| **Frontend** | Angular 19/21 with Bootstrap & Keycloak-JS | Matches Reference Repository 2 architecture and components. |

---

## 4. Architectural Decisions & Guiding Principles

1. **Dual-Channel Event Architecture:**
   - **Axon Server:** Sole source of truth for Event Sourcing, Aggregate history, and Command Bus routing within microservice boundaries.
   - **Apache Kafka:** Inter-service event broadcasting and real-time streaming analytics engine (`order-events` topic).
2. **Strict CQRS Separation:**
   - Commands mutate state and validate domain invariants; Queries never mutate state.
   - Separate schemas/tables for read-side projections.
3. **Event-Driven Eventual Consistency:**
   - Order placement triggers inventory checks and reservations via Saga orchestration or event listening with compensation on failure.
4. **Zero Shared Code Monolith:**
   - Common events between services are kept lightweight DTOs; no shared heavy entity libraries across independent services.
