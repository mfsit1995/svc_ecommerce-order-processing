# Low Level Design: E-commerce Order Processing System

## 1. Introduction

### Purpose

This Low Level Design document describes the Java Spring Boot implementation details for the E-commerce Order Processing System. It defines the APIs, classes, database tables, scheduler behavior, validation rules, error handling, logging, and test considerations required to implement the assignment features.

### Scope

The scope is limited strictly to the following features:

- Create Order with multiple items
- Retrieve Order by ID
- Update Order Status
  - Automatically move `PENDING` orders to `PROCESSING` every 5 minutes
  - Manually update orders to `SHIPPED` or `DELIVERED`
- List Orders with optional status filter
- Cancel Order only when status is `PENDING`

No payment, inventory, authentication, notification, cart, product catalog, or shipment-provider integrations are included.

## 2. Functional Specifications

### 2.1 Create Order

Customers can place an order with one or more order items.

Processing rules:

- Request must include customer details.
- Request must include at least one order item.
- Each item must include product ID, product name, quantity, and unit price.
- Quantity must be at least `1`.
- New orders are created with status `PENDING`.
- Order creation persists `Customer`, `Order`, and all `OrderItem` records.

### 2.2 Retrieve Order by ID

Customers can retrieve complete order details by order ID.

Processing rules:

- If the order exists, return order details with customer and item information.
- If the order does not exist, return `404 Not Found`.

### 2.3 Update Order Status

Order status values are:

- `PENDING`
- `PROCESSING`
- `SHIPPED`
- `DELIVERED`

Processing rules:

- Background job updates all `PENDING` orders to `PROCESSING`.
- Background job runs every 5 minutes.
- Manual status updates are allowed only to `SHIPPED` or `DELIVERED`.
- Manual updates to `PENDING` or `PROCESSING` are rejected.
- `updatedAt` is updated whenever status changes.

### 2.4 List Orders

Users can retrieve all orders.

Processing rules:

- If no status filter is provided, return all orders.
- If status filter is provided, return only orders matching that status.
- Returned order details include customer and items.

### 2.5 Cancel Order

Customers can cancel an order only if it is still in `PENDING` status.

Processing rules:

- If order status is `PENDING`, the order is deleted.
- If order status is not `PENDING`, cancellation is rejected.
- If the order does not exist, return `404 Not Found`.

## 3. API Specifications

Base path:

```text
/api/orders
```

### 3.1 Create Order

Method:

```text
POST /api/orders
```

Request JSON:

```json
{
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
}
```

Response JSON:

```json
{
  "id": 1,
  "customer": {
    "id": 1,
    "name": "Mukund Kumar Pandey",
    "email": "mukund@example.com"
  },
  "items": [
    {
      "id": 1,
      "productId": "SKU-100",
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 2499.00
    }
  ],
  "status": "PENDING",
  "createdAt": "2026-06-04T19:00:00",
  "updatedAt": "2026-06-04T19:00:00"
}
```

Success status:

```text
201 Created
```

Validation rules:

- `customer` is required.
- `customer.name` is required.
- `customer.email` is required and must be a valid email.
- `items` must not be empty.
- `items[].productId` is required.
- `items[].productName` is required.
- `items[].quantity` is required and must be at least `1`.
- `items[].unitPrice` is required.

### 3.2 Retrieve Order by ID

Method:

```text
GET /api/orders/{id}
```

Response JSON:

```json
{
  "id": 1,
  "customer": {
    "id": 1,
    "name": "Mukund Kumar Pandey",
    "email": "mukund@example.com"
  },
  "items": [
    {
      "id": 1,
      "productId": "SKU-100",
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 2499.00
    }
  ],
  "status": "PENDING",
  "createdAt": "2026-06-04T19:00:00",
  "updatedAt": "2026-06-04T19:00:00"
}
```

Success status:

```text
200 OK
```

Error status:

```text
404 Not Found
```

### 3.3 Update Order Status

Method:

```text
PATCH /api/orders/{id}/status
```

Request JSON:

```json
{
  "status": "SHIPPED"
}
```

Response JSON:

```json
{
  "id": 1,
  "customer": {
    "id": 1,
    "name": "Mukund Kumar Pandey",
    "email": "mukund@example.com"
  },
  "items": [
    {
      "id": 1,
      "productId": "SKU-100",
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 2499.00
    }
  ],
  "status": "SHIPPED",
  "createdAt": "2026-06-04T19:00:00",
  "updatedAt": "2026-06-04T19:05:00"
}
```

Success status:

```text
200 OK
```

Validation rules:

- `status` is required.
- Manual status value must be `SHIPPED` or `DELIVERED`.

Error statuses:

```text
400 Bad Request
404 Not Found
```

### 3.4 List Orders

Method:

```text
GET /api/orders
```

Optional filter:

```text
GET /api/orders?status=PENDING
```

Response JSON:

```json
[
  {
    "id": 1,
    "customer": {
      "id": 1,
      "name": "Mukund Kumar Pandey",
      "email": "mukund@example.com"
    },
    "items": [
      {
        "id": 1,
        "productId": "SKU-100",
        "productName": "Mechanical Keyboard",
        "quantity": 1,
        "unitPrice": 2499.00
      }
    ],
    "status": "PENDING",
    "createdAt": "2026-06-04T19:00:00",
    "updatedAt": "2026-06-04T19:00:00"
  }
]
```

Success status:

```text
200 OK
```

Validation rules:

- Optional `status` must be one of `PENDING`, `PROCESSING`, `SHIPPED`, `DELIVERED`.

### 3.5 Cancel Order

Method:

```text
DELETE /api/orders/{id}
```

Response JSON:

```json
{
  "id": 1,
  "customer": {
    "id": 1,
    "name": "Mukund Kumar Pandey",
    "email": "mukund@example.com"
  },
  "items": [
    {
      "id": 1,
      "productId": "SKU-100",
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 2499.00
    }
  ],
  "status": "PENDING",
  "createdAt": "2026-06-04T19:00:00",
  "updatedAt": "2026-06-04T19:00:00"
}
```

Success status:

```text
200 OK
```

Validation rules:

- Order must exist.
- Order status must be `PENDING`.

Error statuses:

```text
400 Bad Request
404 Not Found
```

### Error Response Format

```json
{
  "message": "Only PENDING orders can be cancelled",
  "timestamp": "2026-06-04T19:00:00"
}
```

## 4. Class Design

### 4.1 Entity Classes

#### Customer

Fields:

- `Long id`
- `String name`
- `String email`

JPA mapping:

- Table: `customers`
- Primary key: `id`

#### Order

Fields:

- `Long id`
- `Customer customer`
- `List<OrderItem> items`
- `OrderStatus status`
- `LocalDateTime createdAt`
- `LocalDateTime updatedAt`

JPA mapping:

- Table: `orders`
- Primary key: `id`
- Many-to-one relationship with `Customer`
- One-to-many relationship with `OrderItem`

Methods:

- `addItem(OrderItem item)`

#### OrderItem

Fields:

- `Long id`
- `Order order`
- `String productId`
- `String productName`
- `Integer quantity`
- `BigDecimal unitPrice`

JPA mapping:

- Table: `order_items`
- Primary key: `id`
- Many-to-one relationship with `Order`

### 4.2 Enum

#### OrderStatus

Values:

```text
PENDING
PROCESSING
SHIPPED
DELIVERED
```

### 4.3 DTO Classes

#### CreateOrderRequest

Fields:

- `CustomerRequest customer`
- `List<OrderItemRequest> items`

Nested classes:

- `CustomerRequest`
- `OrderItemRequest`

#### UpdateOrderStatusRequest

Fields:

- `OrderStatus status`

#### OrderResponse

Fields:

- `Long id`
- `CustomerResponse customer`
- `List<OrderItemResponse> items`
- `OrderStatus status`
- `LocalDateTime createdAt`
- `LocalDateTime updatedAt`

### 4.4 Controller Class

#### OrderController

Base path:

```text
/api/orders
```

Methods:

- `createOrder(CreateOrderRequest request)`
- `getOrderById(Long id)`
- `updateOrderStatus(Long id, UpdateOrderStatusRequest request)`
- `listOrders(OrderStatus status)`
- `cancelOrder(Long id)`

### 4.5 Service Class

#### OrderService

Methods:

- `Order createOrder(CreateOrderRequest request)`
- `Order getOrderById(Long id)`
- `List<Order> listOrders(OrderStatus status)`
- `Order updateOrderStatus(Long id, OrderStatus status)`
- `Order cancelOrder(Long id)`
- `int processPendingOrders()`

Business rules:

- New orders are created as `PENDING`.
- Manual status updates are allowed only to `SHIPPED` or `DELIVERED`.
- Cancellation is allowed only for `PENDING` orders.
- Scheduler processing updates `PENDING` orders to `PROCESSING`.

### 4.6 Repository Interfaces

#### OrderRepository

Extends:

```text
JpaRepository<Order, Long>
```

Methods:

- `List<Order> findAllByStatus(OrderStatus status)`
- `List<Order> findAll()`
- `Optional<Order> findByIdWithCustomerAndItems(Long id)`
- `int updateStatusForAllMatching(OrderStatus currentStatus, OrderStatus newStatus)`

#### CustomerRepository

Extends:

```text
JpaRepository<Customer, Long>
```

#### OrderItemRepository

Extends:

```text
JpaRepository<OrderItem, Long>
```

## 5. Database Design

### 5.1 customers

Columns:

| Column | Type | Constraint |
| --- | --- | --- |
| id | BIGINT | Primary key, auto-generated |
| name | VARCHAR | Not null |
| email | VARCHAR | Not null |

### 5.2 orders

Columns:

| Column | Type | Constraint |
| --- | --- | --- |
| id | BIGINT | Primary key, auto-generated |
| customer_id | BIGINT | Foreign key to `customers.id`, not null |
| status | VARCHAR | Not null |
| created_at | TIMESTAMP | Not null |
| updated_at | TIMESTAMP | Not null |

Relationships:

- Many orders can belong to one customer.

### 5.3 order_items

Columns:

| Column | Type | Constraint |
| --- | --- | --- |
| id | BIGINT | Primary key, auto-generated |
| order_id | BIGINT | Foreign key to `orders.id`, not null |
| product_id | VARCHAR | Not null |
| product_name | VARCHAR | Not null |
| quantity | INTEGER | Not null |
| unit_price | DECIMAL(12,2) | Not null |

Relationships:

- One order can have multiple order items.
- Each order item belongs to one order.

## 6. Sequence Diagrams

### 6.1 Create Order

```mermaid
sequenceDiagram
    participant Client
    participant OrderController
    participant OrderService
    participant OrderRepository
    participant Database

    Client->>OrderController: POST /api/orders
    OrderController->>OrderController: Validate request
    OrderController->>OrderService: createOrder(request)
    OrderService->>OrderService: Build Customer, Order, OrderItems
    OrderService->>OrderService: Set status PENDING
    OrderService->>OrderRepository: save(order)
    OrderRepository->>Database: Insert customer, order, order_items
    Database-->>OrderRepository: Persisted records
    OrderRepository-->>OrderService: Saved order
    OrderService-->>OrderController: Order
    OrderController-->>Client: 201 Created
```

### 6.2 Cancel Order

```mermaid
sequenceDiagram
    participant Client
    participant OrderController
    participant OrderService
    participant OrderRepository
    participant Database

    Client->>OrderController: DELETE /api/orders/{id}
    OrderController->>OrderService: cancelOrder(id)
    OrderService->>OrderRepository: findByIdWithCustomerAndItems(id)
    OrderRepository->>Database: Select order
    Database-->>OrderRepository: Order data
    OrderRepository-->>OrderService: Order
    OrderService->>OrderService: Validate status is PENDING
    OrderService->>OrderRepository: delete(order)
    OrderRepository->>Database: Delete order and order_items
    OrderService-->>OrderController: Cancelled order details
    OrderController-->>Client: 200 OK
```

### 6.3 Background Job Status Update

```mermaid
sequenceDiagram
    participant Scheduler
    participant OrderService
    participant OrderRepository
    participant Database

    Scheduler->>OrderService: processPendingOrders()
    OrderService->>OrderRepository: updateStatusForAllMatching(PENDING, PROCESSING)
    OrderRepository->>Database: Update orders where status = PENDING
    Database-->>OrderRepository: Updated row count
    OrderRepository-->>OrderService: Updated row count
    OrderService-->>Scheduler: Updated row count
    Scheduler->>Scheduler: Log updated count
```

## 7. Scheduler Design

### Class

```text
OrderProcessingScheduler
```

### Trigger

```text
@Scheduled(fixedRateString = "${orders.processing-job.fixed-rate-ms:300000}")
```

### Frequency

```text
300000 milliseconds = 5 minutes
```

### Logic

1. Scheduler invokes `OrderService.processPendingOrders()`.
2. Service calls repository bulk update.
3. Repository updates all orders where status is `PENDING`.
4. Matching rows are updated to `PROCESSING`.
5. `updatedAt` is updated during the bulk update.
6. Scheduler logs the number of updated orders.

## 8. Error Handling & Logging

### Error Handling

Centralized error handling is implemented using:

```text
ApiExceptionHandler
```

Handled exceptions:

- `EntityNotFoundException`
- `IllegalArgumentException`
- `MethodArgumentNotValidException`

Error mapping:

| Exception | HTTP Status |
| --- | --- |
| EntityNotFoundException | 404 Not Found |
| IllegalArgumentException | 400 Bad Request |
| MethodArgumentNotValidException | 400 Bad Request |

### Logging

Logging is implemented in the scheduler using SLF4J.

Logged scheduler event:

- Number of orders moved from `PENDING` to `PROCESSING`

## 9. Testing Considerations

### Unit Tests

Service layer tests should verify:

- Creating an order sets status to `PENDING`.
- Creating an order supports multiple items.
- Cancelling a `PENDING` order succeeds.
- Cancelling a non-`PENDING` order fails.
- Manual status update allows `SHIPPED`.
- Manual status update allows `DELIVERED`.
- Manual status update rejects `PENDING` and `PROCESSING`.
- Background processing updates `PENDING` orders to `PROCESSING`.

### Integration Tests

REST API integration tests should verify:

- `POST /api/orders` creates an order.
- `GET /api/orders/{id}` retrieves order details.
- `PATCH /api/orders/{id}/status` updates status to `SHIPPED` or `DELIVERED`.
- `GET /api/orders` lists orders.
- `GET /api/orders?status=PENDING` filters orders by status.
- `DELETE /api/orders/{id}` cancels only `PENDING` orders.

### Edge Cases

Test cases should cover:

- Create order with empty items list.
- Create order with missing customer.
- Create order with invalid customer email.
- Create order with item quantity less than `1`.
- Retrieve order with non-existing ID.
- Update order with unsupported manual status.
- Cancel order with non-existing ID.
- Cancel order when status is `PROCESSING`, `SHIPPED`, or `DELIVERED`.
- List orders when no orders exist.
