package com.ecommerce.orderprocessing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.orderprocessing.dto.CreateOrderRequest;
import com.ecommerce.orderprocessing.entity.Customer;
import com.ecommerce.orderprocessing.entity.Order;
import com.ecommerce.orderprocessing.entity.OrderStatus;
import com.ecommerce.orderprocessing.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createOrderCreatesPendingOrderWithMultipleItems() {
        CreateOrderRequest request = new CreateOrderRequest(
                new CreateOrderRequest.CustomerRequest("Mukund", "mukund@example.com"),
                Arrays.asList(
                        new CreateOrderRequest.OrderItemRequest("SKU-1", "Keyboard", 1, BigDecimal.valueOf(1200)),
                        new CreateOrderRequest.OrderItemRequest("SKU-2", "Mouse", 2, BigDecimal.valueOf(600))
                )
        );
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.createOrder(request);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getItems()).allMatch(item -> item.getOrder() == order);
    }

    @Test
    void cancelOrderAllowsOnlyPendingOrders() {
        Order processingOrder = Order.builder()
                .id(1L)
                .customer(Customer.builder().name("Mukund").email("mukund@example.com").build())
                .status(OrderStatus.PROCESSING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        when(orderRepository.findByIdWithCustomerAndItems(1L)).thenReturn(Optional.of(processingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Only PENDING orders can be cancelled");
    }

    @Test
    void processPendingOrdersMovesPendingToProcessing() {
        when(orderRepository.updateStatusForAllMatching(OrderStatus.PENDING, OrderStatus.PROCESSING))
                .thenReturn(3);

        int updated = orderService.processPendingOrders();

        assertThat(updated).isEqualTo(3);
        verify(orderRepository).updateStatusForAllMatching(OrderStatus.PENDING, OrderStatus.PROCESSING);
    }
}
