package com.ecommerce.orderprocessing.repository;

import com.ecommerce.orderprocessing.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
