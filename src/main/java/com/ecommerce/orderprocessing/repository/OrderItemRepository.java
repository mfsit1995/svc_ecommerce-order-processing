package com.ecommerce.orderprocessing.repository;

import com.ecommerce.orderprocessing.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
}
