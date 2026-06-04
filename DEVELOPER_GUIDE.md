# Developer Guide: E-commerce Order Processing System

## 1. Project Overview

This project is a Java Spring Boot backend for basic e-commerce order processing.

It supports only these operations:

- Create an order with multiple items
- Retrieve an order by ID
- List orders with optional status filter
- Manually update order status to `SHIPPED` or `DELIVERED`
- Automatically move `PENDING` orders to `PROCESSING`
- Cancel an order only when it is still `PENDING`

The project follows standard Spring Boot layering:

```text
Controller -> Service -> Repository -> Database
```

Main packages:

```text
com.ecommerce.orderprocessing.controller
com.ecommerce.orderprocessing.service
com.ecommerce.orderprocessing.repository
com.ecommerce.orderprocessing.entity
com.ecommerce.orderprocessing.dto
com.ecommerce.orderprocessing.scheduler
com.ecommerce.orderprocessing.config
```

## 2. Important Classes

### OrderProcessingApplication

This is the Spring Boot entry point.

```java
@EnableScheduling
@SpringBootApplication
public class OrderProcessingApplication
```

Important point:

- `@EnableScheduling` enables the background job.

### OrderController

Handles REST API requests.

Base path:

```text
/api/orders
```

It does not contain business logic. It receives requests, delegates to `OrderService`, and returns API responses.

### OrderService

Contains core business rules:

- New orders start as `PENDING`
- Manual updates are allowed only to `SHIPPED` or `DELIVERED`
- Only `PENDING` orders can be cancelled
- Background job changes `PENDING` orders to `PROCESSING`

### OrderRepository

Handles database access using Spring Data JPA.

Important methods:

```java
findByIdWithCustomerAndItems(Long id)
findAllByStatus(OrderStatus status)
updateStatusForAllMatching(OrderStatus currentStatus, OrderStatus newStatus)
```

### OrderProcessingScheduler

Runs automatically every 5 minutes and moves all `PENDING` orders to `PROCESSING`.

## 3. Order Status Lifecycle

Supported statuses:

```text
PENDING -> PROCESSING -> SHIPPED -> DELIVERED
```

How status changes happen:

```text
PENDING
  |
  | background job every 5 minutes
  v
PROCESSING
  |
  | manual API update
  v
SHIPPED
  |
  | manual API update
  v
DELIVERED
```

Important:

- `PENDING -> PROCESSING` is automatic.
- `SHIPPED` and `DELIVERED` are manual updates.
- Manual update to `PENDING` or `PROCESSING` is rejected.
- There is no `CANCELLED` status because the assignment did not require it.
- Cancel currently deletes the order if it is still `PENDING`.

## 4. Endpoint Flow Explanation

## 4.1 Create Order

Endpoint:

```text
POST /api/orders
```

Controller method:

```java
OrderController.createOrder(CreateOrderRequest request)
```

Service method:

```java
OrderService.createOrder(CreateOrderRequest request)
```

Request example:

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

Step-by-step flow:

1. Client sends `POST /api/orders`.
2. `OrderController` receives `CreateOrderRequest`.
3. Spring validates the request using annotations like `@NotNull`, `@NotEmpty`, `@NotBlank`, `@Email`, and `@Min`.
4. Controller calls `orderService.createOrder(request)`.
5. Service creates a `Customer` entity from request customer data.
6. Service creates an `Order` entity.
7. Service sets order status to `PENDING`.
8. Service sets `createdAt` and `updatedAt`.
9. Service creates one `OrderItem` entity for each item in the request.
10. Each item is linked to the order using `order.addItem(item)`.
11. Service calls `orderRepository.save(order)`.
12. JPA saves the customer, order, and order items.
13. Controller converts the saved order to `OrderResponse`.
14. API returns `201 Created`.

Technical note:

- `Order` has cascade mapping for customer and items, so saving the order persists related records.
- `OrderItem` stores `productId`, `productName`, `quantity`, and `unitPrice`.

## 4.2 Retrieve Order by ID

Endpoint:

```text
GET /api/orders/{id}
```

Controller method:

```java
OrderController.getOrderById(Long id)
```

Service method:

```java
OrderService.getOrderById(Long id)
```

Step-by-step flow:

1. Client sends `GET /api/orders/1`.
2. Controller receives the order ID from the path.
3. Controller calls `orderService.getOrderById(id)`.
4. Service calls `orderRepository.findByIdWithCustomerAndItems(id)`.
5. Repository fetches the order with customer and items.
6. If found, service returns the order.
7. Controller converts it to `OrderResponse`.
8. API returns `200 OK`.
9. If not found, service throws `EntityNotFoundException`.
10. `ApiExceptionHandler` converts it to `404 Not Found`.

Technical note:

- The repository query fetches customer and items together to avoid lazy-loading issues during response conversion.

## 4.3 List Orders

Endpoint:

```text
GET /api/orders
```

Optional status filter:

```text
GET /api/orders?status=PENDING
```

Controller method:

```java
OrderController.listOrders(OrderStatus status)
```

Service method:

```java
OrderService.listOrders(OrderStatus status)
```

Step-by-step flow:

1. Client sends `GET /api/orders`.
2. Controller receives optional `status` query parameter.
3. If status is not provided, service calls `orderRepository.findAll()`.
4. If status is provided, service calls `orderRepository.findAllByStatus(status)`.
5. Repository returns matching orders.
6. Controller converts each order to `OrderResponse`.
7. API returns `200 OK` with a list.

Example:

```text
GET /api/orders?status=PROCESSING
```

This returns only orders whose status is `PROCESSING`.

## 4.4 Manual Status Update

Endpoint requested in OpenAPI:

```text
PUT /orders/{id}/status
```

Implemented Spring Boot endpoint:

```text
PATCH /api/orders/{id}/status
```

Controller method:

```java
OrderController.updateOrderStatus(Long id, UpdateOrderStatusRequest request)
```

Service method:

```java
OrderService.updateOrderStatus(Long id, OrderStatus status)
```

Request example:

```json
{
  "status": "SHIPPED"
}
```

Step-by-step flow:

1. Client sends status update request.
2. Controller receives order ID and requested status.
3. Controller calls `orderService.updateOrderStatus(id, request.getStatus())`.
4. Service checks if requested status is `SHIPPED` or `DELIVERED`.
5. If status is `PENDING` or `PROCESSING`, service throws `IllegalArgumentException`.
6. Service fetches order by ID.
7. If order does not exist, service throws `EntityNotFoundException`.
8. Service updates `order.status`.
9. Service updates `updatedAt`.
10. Transaction commits the changed entity.
11. Controller returns updated `OrderResponse`.

Allowed manual statuses:

```text
SHIPPED
DELIVERED
```

Rejected manual statuses:

```text
PENDING
PROCESSING
```

## 4.5 Cancel Order

Endpoint:

```text
DELETE /api/orders/{id}
```

Controller method:

```java
OrderController.cancelOrder(Long id)
```

Service method:

```java
OrderService.cancelOrder(Long id)
```

Step-by-step flow:

1. Client sends `DELETE /api/orders/1`.
2. Controller receives order ID.
3. Controller calls `orderService.cancelOrder(id)`.
4. Service fetches the order by ID.
5. If order does not exist, service throws `EntityNotFoundException`.
6. Service checks order status.
7. If status is not `PENDING`, service throws `IllegalArgumentException`.
8. If status is `PENDING`, service calls `orderRepository.delete(order)`.
9. JPA deletes the order.
10. Because order items are mapped with orphan removal, related order items are deleted with the order.
11. Controller returns the cancelled order details.

Important explanation:

- Cancel is allowed only before processing starts.
- Once background job changes order status to `PROCESSING`, the order can no longer be cancelled.

## 5. Background Job Flow

Class:

```java
OrderProcessingScheduler
```

Scheduler method:

```java
processPendingOrders()
```

Annotation:

```java
@Scheduled(fixedRateString = "${orders.processing-job.fixed-rate-ms:300000}")
```

Configured value:

```yaml
orders:
  processing-job:
    fixed-rate-ms: 300000
```

Meaning:

```text
300000 milliseconds = 5 minutes
```

Step-by-step flow:

1. Spring starts the application.
2. `@EnableScheduling` enables scheduled jobs.
3. Every 5 minutes, Spring invokes `OrderProcessingScheduler.processPendingOrders()`.
4. Scheduler calls `orderService.processPendingOrders()`.
5. Service calls:

```java
orderRepository.updateStatusForAllMatching(OrderStatus.PENDING, OrderStatus.PROCESSING)
```

6. Repository executes a bulk update query.
7. All orders with status `PENDING` become `PROCESSING`.
8. `updatedAt` is updated using `CURRENT_TIMESTAMP`.
9. Repository returns number of updated rows.
10. Scheduler logs the count.

Example log:

```text
Moved 3 PENDING orders to PROCESSING
```

## 6. Database Flow

Tables:

```text
customers
orders
order_items
```

Relationship:

```text
Customer 1 ---- * Order 1 ---- * OrderItem
```

Meaning:

- One customer can have many orders.
- One order can have many items.
- Each item belongs to one order.

Important columns:

```text
customers.id
orders.id
orders.customer_id
orders.status
order_items.order_id
```

## 7. Error Handling Flow

Class:

```java
ApiExceptionHandler
```

Handled cases:

```text
EntityNotFoundException -> 404 Not Found
IllegalArgumentException -> 400 Bad Request
MethodArgumentNotValidException -> 400 Bad Request
```

Example error response:

```json
{
  "message": "Only PENDING orders can be cancelled",
  "timestamp": "2026-06-04T19:00:00"
}
```

Common examples:

- Invalid request body: `400 Bad Request`
- Manual status update to `PROCESSING`: `400 Bad Request`
- Cancel non-`PENDING` order: `400 Bad Request`
- Order ID not found: `404 Not Found`

## 8. How to Explain the Full Order Journey

Use this explanation in interviews or code walkthroughs:

An order starts when the client calls the create order API with customer details and multiple items. The controller validates the request and passes it to the service. The service creates customer, order, and item entities, sets the initial order status to `PENDING`, links items to the order, and saves everything through the JPA repository.

After creation, the order can be retrieved by ID or listed with other orders. If no status filter is passed, all orders are returned. If a status filter is passed, only matching orders are returned.

The system has a scheduler enabled by `@EnableScheduling`. Every 5 minutes, the scheduler calls the service method that bulk updates all `PENDING` orders to `PROCESSING`. This is how automatic processing starts.

Manual status changes are allowed only for later lifecycle stages: `SHIPPED` and `DELIVERED`. The service rejects manual attempts to set `PENDING` or `PROCESSING` because `PROCESSING` is controlled by the background job.

Cancellation is allowed only while the order is still `PENDING`. Once the background job moves the order to `PROCESSING`, cancellation is rejected.

## 9. Quick Endpoint Summary

| Action | Implemented Endpoint | Main Class Flow |
| --- | --- | --- |
| Create order | `POST /api/orders` | Controller -> Service -> Repository |
| Retrieve order | `GET /api/orders/{id}` | Controller -> Service -> Repository |
| List orders | `GET /api/orders?status=PENDING` | Controller -> Service -> Repository |
| Update status | `PATCH /api/orders/{id}/status` | Controller -> Service -> Repository |
| Cancel order | `DELETE /api/orders/{id}` | Controller -> Service -> Repository |

## 10. Key Points to Remember

- Initial status is always `PENDING`.
- Background job changes `PENDING` to `PROCESSING`.
- Manual status update supports only `SHIPPED` and `DELIVERED`.
- Cancel works only for `PENDING`.
- There is no `CANCELLED` enum because it was not required.
- Business rules are implemented in `OrderService`.
- API request handling is implemented in `OrderController`.
- Database operations are handled by Spring Data JPA repositories.
- Scheduler logic is implemented in `OrderProcessingScheduler`.
