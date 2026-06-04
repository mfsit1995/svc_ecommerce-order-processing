# E-commerce Order Processing System

## Project Overview

This is a Maven-based Java Spring Boot service for basic e-commerce order processing. It supports only the assignment-required workflows:

- Create Order with multiple items
- Retrieve Order by ID
- Update Order Status manually to `SHIPPED` or `DELIVERED`
- Move `PENDING` orders to `PROCESSING` through a scheduled background job every 5 minutes
- List Orders with an optional status filter
- Cancel Order only when the order is `PENDING`

## Project Structure

```text
ecommerce-order-processing/
├── README.md
├── HLD.md
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── ecommerce/
│   │   │           └── orderprocessing/
│   │   │               ├── OrderProcessingApplication.java
│   │   │               ├── config/
│   │   │               │   ├── ApiExceptionHandler.java
│   │   │               │   └── SchedulerConfig.java
│   │   │               ├── controller/
│   │   │               │   └── OrderController.java
│   │   │               ├── dto/
│   │   │               │   ├── CreateOrderRequest.java
│   │   │               │   ├── OrderResponse.java
│   │   │               │   └── UpdateOrderStatusRequest.java
│   │   │               ├── entity/
│   │   │               │   ├── Customer.java
│   │   │               │   ├── Order.java
│   │   │               │   ├── OrderItem.java
│   │   │               │   └── OrderStatus.java
│   │   │               ├── repository/
│   │   │               │   ├── CustomerRepository.java
│   │   │               │   ├── OrderItemRepository.java
│   │   │               │   └── OrderRepository.java
│   │   │               ├── scheduler/
│   │   │               │   └── OrderProcessingScheduler.java
│   │   │               └── service/
│   │   │                   └── OrderService.java
│   │   └── resources/
│   │       └── application.yml
│   └── test/
│       └── java/
│           └── com/
│               └── ecommerce/
│                   └── orderprocessing/
│                       ├── controller/
│                       │   └── OrderControllerIntegrationTest.java
│                       └── service/
│                           └── OrderServiceTest.java
```

## Prerequisites

- Java 8+
- Maven 3.8+
- Spring Boot 2.7.x

## Setup Instructions

Clone the repository:

```bash
git clone <repository-url>
cd ecommerce-order-processing
```

Build the project:

```bash
mvn clean package
```

Run the application:

```bash
mvn spring-boot:run
```

The service starts on:

```text
http://localhost:8080
```

The default local database is H2 in-memory. The H2 console is available at:

```text
http://localhost:8080/h2-console
```

Default JDBC URL:

```text
jdbc:h2:mem:ordersdb
```

## Background Job

Scheduling is enabled through `@EnableScheduling` in `OrderProcessingApplication`.

The background job runs every 5 minutes and updates all `PENDING` orders to `PROCESSING`.

Default configuration:

```yaml
orders:
  processing-job:
    fixed-rate-ms: 300000
```

To change the interval locally, update `orders.processing-job.fixed-rate-ms` in `src/main/resources/application.yml`.

## API Examples

### Create Order

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customer": {
      "name": "Mukund Kumar Pandey",
      "email": "mukund@example.com"
    },
    "items": [
      {
        "productId": "SKU-100",
        "productName": "Mechanical Keyboard",
        "quantity": 1,
        "unitPrice": 2499.00
      },
      {
        "productId": "SKU-200",
        "productName": "Wireless Mouse",
        "quantity": 2,
        "unitPrice": 799.00
      }
    ]
  }'
```

### Retrieve Order by ID

```bash
curl http://localhost:8080/api/orders/1
```

### Update Order Status

Manual updates are allowed only to `SHIPPED` or `DELIVERED`.

```bash
curl -X PATCH http://localhost:8080/api/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "SHIPPED"
  }'
```

```bash
curl -X PATCH http://localhost:8080/api/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{
    "status": "DELIVERED"
  }'
```

### List Orders

List all orders:

```bash
curl http://localhost:8080/api/orders
```

List orders by status:

```bash
curl "http://localhost:8080/api/orders?status=PENDING"
```

Allowed status values:

```text
PENDING, PROCESSING, SHIPPED, DELIVERED
```

### Cancel Order

Cancellation is allowed only when the order status is `PENDING`.

```bash
curl -X DELETE http://localhost:8080/api/orders/1
```

## Testing Instructions

Run all tests:

```bash
mvn test
```

Test coverage includes:

- JUnit unit tests for service-level order rules
- Mockito-based repository mocking in service tests
- Spring Boot integration tests for REST API behavior using MockMvc

Recommended LLD expansion areas:

- Add request/response validation details
- Define database indexes and constraints
- Add explicit state transition rules if the assignment expands beyond the current required status updates
