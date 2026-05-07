package com.interview.orderservice.repository;

import com.interview.orderservice.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // Eagerly load items + products in one query to avoid N+1 on GET /orders/{id}
    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.id = :id
            """)
    java.util.Optional<Order> findByIdWithItems(@Param("id") Long id);
}
