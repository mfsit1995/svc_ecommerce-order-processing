# High Level Design: E-commerce Order Processing System

## 1. Overview

This document describes the High Level Design (HLD) for an E-commerce Order Processing System implemented using Java Spring Boot microservices.

The system supports only the following order management capabilities:

1. Create Order with multiple items
2. Retrieve Order by ID
3. Update Order Status
   - Automatic update from `PENDING` to `PROCESSING` through a background job every 5 minutes
   - Manual updates to `SHIPPED` and `DELIVERED`
4. List Orders with optional status filter
5. Cancel Order only when the order is in `PENDING` status

The business domain is intentionally limited to the Order Service. No separate Customer, Payment, Inventory, Notification, Shipping, or Product services are included.

### Goals

- Provide REST APIs for order lifecycle management.
- Persist orders, order items, and customer information.
- Enforce valid order status transitions.
- Run a scheduled background job every 5 minutes to move eligible orders from `PENDING` to `PROCESSING`.
- Use standard microservice architecture patterns including API Gateway, Service Registry, Database per Service, and Background Job Scheduler.

### Order Status Lifecycle

```text
PENDING -> PROCESSING -> SHIPPED -> DELIVERED
   |
   +-> CANCELLED
```

Rules:

- A newly created order starts in `PENDING`.
- The background job updates `PENDING` orders to `PROCESSING`.
- Manual status updates are allowed only to `SHIPPED` and `DELIVERED`.
- An order can be cancelled only if its current status is `PENDING`.

## 2. Architecture

### Logical Architecture

```mermaid
flowchart LR
    Client[Client / API Consumer]
    Gateway[API Gateway]
    Registry[Service Registry]
    OrderService[Order Service]
    Scheduler[Background Job Scheduler]
    DB[(Order Service Database)]

    Client --> Gateway
    Gateway --> OrderService
    Gateway -. service lookup .-> Registry
    OrderService -. registers / discovers .-> Registry
    Scheduler --> OrderService
    OrderService --> DB
```

### Architecture Style

- **API Gateway Pattern**: All external API requests enter through the API Gateway.
- **Service Registry Pattern**: The Order Service registers itself so the API Gateway can discover available instances.
- **Database per Service Pattern**: The Order Service owns its database. No other service accesses it directly.
- **Background Job Scheduler Pattern**: A scheduled job runs every 5 minutes to process pending orders.

### Technology Stack

| Layer | Technology |
| --- | --- |
| Language | Java |
| Framework | Spring Boot |
| API | Spring Web / REST |
| Persistence | Spring Data JPA / Hibernate |
| Database | MySQL or PostgreSQL |
| Service Discovery | Eureka Server or equivalent service registry |
| API Gateway | Spring Cloud Gateway |
| Scheduler | Spring `@Scheduled` |
| Build Tool | Maven or Gradle |

## 3. Components

### API Gateway

Responsibilities:

- Exposes a single entry point for clients.
- Routes `/orders/**` requests to the Order Service.
- Performs request-level concerns such as authentication checks, rate limiting, and request logging when configured.
- Uses the Service Registry to locate available Order Service instances.

The API Gateway does not contain order business logic.

### Service Registry

Responsibilities:

- Maintains active Order Service instances.
- Allows API Gateway to route requests without hardcoded service locations.
- Supports horizontal scaling by discovering multiple Order Service instances.

### Order Service

The Order Service is the only business microservice in this design.

Responsibilities:

- Create orders with multiple order items.
- Store customer details associated with an order.
- Retrieve order details by order ID.
- List orders with optional status filtering.
- Manually update status to `SHIPPED` or `DELIVERED`.
- Cancel orders only when current status is `PENDING`.
- Automatically move `PENDING` orders to `PROCESSING` using a scheduled background job.
- Enforce status transition rules.
- Own and manage the Order Service database.

### Background Job Scheduler

The background job is implemented inside the Order Service using Spring scheduling.

Responsibilities:

- Runs every 5 minutes.
- Finds orders with status `PENDING`.
- Updates eligible orders to `PROCESSING`.
- Runs inside a transaction to avoid partial updates.
- Logs success and failure counts for operational visibility.

Example schedule:

```java
@Scheduled(fixedRate = 300000)
public void processPendingOrders() {
    // Find PENDING orders and update them to PROCESSING
}
```

### Component Interaction

```mermaid
sequenceDiagram
    participant Client
    participant Gateway as API Gateway
    participant Registry as Service Registry
    participant OrderService as Order Service
    participant DB as Order Database

    Client->>Gateway: HTTP request /orders
    Gateway->>Registry: Discover Order Service
    Registry-->>Gateway: Order Service instance
    Gateway->>OrderService: Forward request
    OrderService->>OrderService: Validate request and business rules
    OrderService->>DB: Read / write order data
    DB-->>OrderService: Persisted result
    OrderService-->>Gateway: API response
    Gateway-->>Client: HTTP response
```

## 4. Data Flow

### Create Order

```mermaid
flowchart TD
    A[Client submits create order request] --> B[API Gateway routes request]
    B --> C[Order Service validates customer and items]
    C --> D[Set initial status to PENDING]
    D --> E[Persist Customer, Order, and OrderItem records]
    E --> F[Return created order response]
```

Steps:

1. Client sends customer details and one or more order items.
2. API Gateway routes the request to Order Service.
3. Order Service validates that at least one item exists.
4. Order Service creates the order with status `PENDING`.
5. Order Service persists order, items, and customer data.
6. Order Service returns the created order.

### Retrieve Order by ID

```mermaid
flowchart TD
    A[Client requests order by ID] --> B[API Gateway routes request]
    B --> C[Order Service fetches order]
    C --> D{Order found?}
    D -- Yes --> E[Return order details]
    D -- No --> F[Return 404 Not Found]
```

### Update Order Status

```mermaid
flowchart TD
    A[Manual status update request] --> B[Validate target status]
    B --> C{Target status allowed?}
    C -- SHIPPED or DELIVERED --> D[Update order status]
    C -- Other status --> E[Return 400 Bad Request]
    D --> F[Persist and return updated order]
```

Manual status updates are limited to:

- `SHIPPED`
- `DELIVERED`

The `PENDING` to `PROCESSING` transition is handled by the background job.

### Background Job Data Flow

```mermaid
flowchart TD
    A[Scheduler triggers every 5 minutes] --> B[Find PENDING orders]
    B --> C{Pending orders found?}
    C -- Yes --> D[Update status to PROCESSING]
    C -- No --> E[Log no pending orders]
    D --> F[Commit transaction]
    F --> G[Log processed count]
```

### List Orders

```mermaid
flowchart TD
    A[Client requests order list] --> B{Status filter provided?}
    B -- Yes --> C[Fetch orders by status]
    B -- No --> D[Fetch all orders]
    C --> E[Return order list]
    D --> E
```

### Cancel Order

```mermaid
flowchart TD
    A[Client requests cancellation] --> B[Fetch order by ID]
    B --> C{Order found?}
    C -- No --> D[Return 404 Not Found]
    C -- Yes --> E{Status is PENDING?}
    E -- Yes --> F[Update status to CANCELLED]
    E -- No --> G[Return 409 Conflict]
    F --> H[Persist and return cancelled order]
```

## 5. Database Design

The Order Service owns its database. The schema contains only the tables needed for this assignment: `Customer`, `Order`, and `OrderItem`.

Because `ORDER` can be a reserved SQL keyword, the physical table name can be `orders` while the logical entity remains `Order`.

### Customer Table

| Column | Type | Description |
| --- | --- | --- |
| `id` | BIGINT / UUID | Primary key |
| `name` | VARCHAR | Customer name |
| `email` | VARCHAR | Customer email |
| `phone` | VARCHAR | Customer phone number |
| `created_at` | TIMESTAMP | Record creation timestamp |
| `updated_at` | TIMESTAMP | Record update timestamp |

### Order Table

| Column | Type | Description |
| --- | --- | --- |
| `id` | BIGINT / UUID | Primary key |
| `customer_id` | BIGINT / UUID | Foreign key to `Customer.id` |
| `status` | VARCHAR / ENUM | `PENDING`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED` |
| `total_amount` | DECIMAL | Total order amount |
| `created_at` | TIMESTAMP | Order creation timestamp |
| `updated_at` | TIMESTAMP | Last update timestamp |

### OrderItem Table

| Column | Type | Description |
| --- | --- | --- |
| `id` | BIGINT / UUID | Primary key |
| `order_id` | BIGINT / UUID | Foreign key to `Order.id` |
| `product_id` | VARCHAR | Product identifier supplied in the order request |
| `product_name` | VARCHAR | Product name supplied in the order request |
| `quantity` | INT | Ordered quantity |
| `unit_price` | DECIMAL | Price per item |
| `line_total` | DECIMAL | `quantity * unit_price` |

### Relationships

```mermaid
erDiagram
    Customer ||--o{ Order : places
    Order ||--|{ OrderItem : contains

    Customer {
        bigint id PK
        string name
        string email
        string phone
        timestamp created_at
        timestamp updated_at
    }

    Order {
        bigint id PK
        bigint customer_id FK
        string status
        decimal total_amount
        timestamp created_at
        timestamp updated_at
    }

    OrderItem {
        bigint id PK
        bigint order_id FK
        string product_id
        string product_name
        int quantity
        decimal unit_price
        decimal line_total
    }
```

### Suggested Indexes

| Table | Index | Purpose |
| --- | --- | --- |
| `orders` | `idx_orders_status` | Efficient status filtering and background job lookup |
| `orders` | `idx_orders_customer_id` | Efficient lookup by customer |
| `order_item` | `idx_order_item_order_id` | Efficient loading of order items |
| `customer` | `idx_customer_email` | Efficient customer lookup by email |

## 6. Non-functional Requirements

### Scalability

- Run multiple instances of the Order Service behind the API Gateway.
- Use the Service Registry for dynamic service discovery.
- Keep the Order Service stateless except for database persistence.
- Add indexes on `status` and `order_id` to support list, filter, and scheduler queries.
- Use pagination for `GET /orders` to avoid returning very large result sets.

### Fault Tolerance

- Use database transactions for create, status update, cancel, and background job operations.
- Make background job updates idempotent by updating only orders currently in `PENDING`.
- Return clear HTTP errors for invalid transitions:
  - `400 Bad Request` for unsupported manual status values
  - `404 Not Found` when an order does not exist
  - `409 Conflict` when cancellation is not allowed
- Configure retries and timeouts at API Gateway for transient failures.
- Log scheduler execution details including start time, end time, processed count, and failure count.

### Security

- Protect APIs using authentication at the API Gateway.
- Use HTTPS for external traffic.
- Validate all request payloads in the Order Service.
- Restrict manual status updates to valid target statuses.
- Prevent SQL injection by using Spring Data JPA parameter binding.
- Store database credentials in environment variables or a secret manager.
- Apply least-privilege database access for the Order Service.

### Observability

- Emit structured application logs for API requests and background job executions.
- Expose health endpoints using Spring Boot Actuator.
- Track metrics such as request count, error count, order creation count, and scheduler processed count.

## 7. README Setup + cURL Verification

This section can be used as the project README for local setup and API verification.

### Dependencies

Required software:

- Java 17 or later
- Maven 3.8+ or Gradle 8+
- MySQL or PostgreSQL
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Validation
- Spring Boot Actuator
- Spring Cloud Gateway
- Eureka Server or equivalent service registry

### Build

For Maven:

```bash
mvn clean install
```

For Gradle:

```bash
./gradlew clean build
```

### Database Configuration

Example environment variables:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/order_db
export DB_USERNAME=order_user
export DB_PASSWORD=order_password
```

Example Spring configuration:

```yaml
spring:
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: update
```

### Run Service Registry

Start the service registry application first:

```bash
mvn spring-boot:run
```

Expected default URL:

```text
http://localhost:8761
```

### Run Order Service

Start the Order Service:

```bash
mvn spring-boot:run
```

Expected default URL:

```text
http://localhost:8081
```

### Run API Gateway

Start the API Gateway:

```bash
mvn spring-boot:run
```

Expected default URL:

```text
http://localhost:8080
```

### Run the Background Job

The background job runs automatically inside the Order Service when scheduling is enabled.

Enable scheduling in the Spring Boot application:

```java
@SpringBootApplication
@EnableScheduling
public class OrderServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }
}
```

Configure the job to run every 5 minutes:

```java
@Scheduled(fixedRate = 300000)
public void processPendingOrders() {
    // Update PENDING orders to PROCESSING
}
```

To verify it:

1. Create an order.
2. Confirm the order status is `PENDING`.
3. Wait for the scheduler to run.
4. Retrieve the order again and confirm the status changed to `PROCESSING`.

### API Endpoints

| Feature | Method | Endpoint |
| --- | --- | --- |
| Create Order | `POST` | `/orders` |
| Retrieve Order by ID | `GET` | `/orders/{orderId}` |
| Update Order Status | `PATCH` | `/orders/{orderId}/status` |
| List Orders | `GET` | `/orders` |
| List Orders by Status | `GET` | `/orders?status={status}` |
| Cancel Order | `POST` | `/orders/{orderId}/cancel` |

Base URL through API Gateway:

```text
http://localhost:8080
```

### Create Order

```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customer": {
      "name": "Mukund Kumar Pandey",
      "email": "mukund@example.com",
      "phone": "9999999999"
    },
    "items": [
      {
        "productId": "P1001",
        "productName": "Wireless Mouse",
        "quantity": 2,
        "unitPrice": 799.00
      },
      {
        "productId": "P1002",
        "productName": "Keyboard",
        "quantity": 1,
        "unitPrice": 1299.00
      }
    ]
  }'
```

Expected result:

- HTTP `201 Created`
- Response contains order ID
- Order status is `PENDING`

### Retrieve Order by ID

```bash
curl -X GET http://localhost:8080/orders/1
```

Expected result:

- HTTP `200 OK`
- Response contains customer, order status, total amount, and order items

### Update Order Status

Manual update to `SHIPPED`:

```bash
curl -X PATCH http://localhost:8080/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "SHIPPED"
  }'
```

Manual update to `DELIVERED`:

```bash
curl -X PATCH http://localhost:8080/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "DELIVERED"
  }'
```

Expected result:

- HTTP `200 OK`
- Response contains updated order status

### List Orders

List all orders:

```bash
curl -X GET http://localhost:8080/orders
```

List orders by status:

```bash
curl -X GET "http://localhost:8080/orders?status=PROCESSING"
```

Expected result:

- HTTP `200 OK`
- Response contains matching orders

### Cancel Order

```bash
curl -X POST http://localhost:8080/orders/1/cancel
```

Expected result when the order is `PENDING`:

- HTTP `200 OK`
- Order status becomes `CANCELLED`

Expected result when the order is not `PENDING`:

- HTTP `409 Conflict`
- Order is not cancelled

