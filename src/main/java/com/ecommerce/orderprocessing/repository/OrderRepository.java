package com.ecommerce.orderprocessing.repository;

import com.ecommerce.orderprocessing.entity.Order;
import com.ecommerce.orderprocessing.entity.OrderStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"customer", "items"})
    List<Order> findAllByStatus(OrderStatus status);

    @Override
    @EntityGraph(attributePaths = {"customer", "items"})
    List<Order> findAll();

    @Query("select distinct o from CustomerOrder o join fetch o.customer left join fetch o.items where o.id = :id")
    Optional<Order> findByIdWithCustomerAndItems(@Param("id") Long id);

    @Modifying
    @Query("update CustomerOrder o set o.status = :newStatus, o.updatedAt = CURRENT_TIMESTAMP where o.status = :currentStatus")
    int updateStatusForAllMatching(@Param("currentStatus") OrderStatus currentStatus,
                                   @Param("newStatus") OrderStatus newStatus);
}
