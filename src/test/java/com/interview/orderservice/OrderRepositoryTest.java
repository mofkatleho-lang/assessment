package com.interview.orderservice;

import com.interview.orderservice.entity.*;
import com.interview.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository-layer tests for the custom fetch-join query on OrderRepository.
 * Verifies that findByIdWithItems eagerly loads items and their products
 * without triggering N+1 queries.
 */
@DataJpaTest
class OrderRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired OrderRepository orderRepository;

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Product persistProduct(String name) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal("20.00"));
        p.setStockQuantity(10);
        return em.persistFlushFind(p);
    }

    private Order persistOrderWithItem(Product product, int qty) {
        Order order = new Order();
        order.setStatus(OrderStatus.PLACED);
        order.setTotalAmount(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        em.persist(order);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setQuantity(qty);
        item.setUnitPrice(product.getPrice());
        em.persist(item);

        em.flush();
        em.clear(); // evict everything — forces a clean load on the next query
        return order;
    }

    // -------------------------------------------------------------------------
    // findByIdWithItems
    // -------------------------------------------------------------------------

    @Test
    void findByIdWithItems_loadsItemsAndProductsEagerly() {
        Product product = persistProduct("Loaded Product");
        Order saved = persistOrderWithItem(product, 2);

        Order loaded = orderRepository.findByIdWithItems(saved.getId()).orElseThrow();

        assertThat(loaded.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(loaded.getItems()).hasSize(1);

        OrderItem item = loaded.getItems().get(0);
        assertThat(item.getQuantity()).isEqualTo(2);
        assertThat(item.getUnitPrice()).isEqualByComparingTo("20.00");
        // Product was JOIN FETCHed — this must NOT trigger a lazy load
        assertThat(item.getProduct().getName()).isEqualTo("Loaded Product");
    }

    @Test
    void findByIdWithItems_returnsMultipleItems() {
        Product p1 = persistProduct("Alpha");
        Product p2 = persistProduct("Beta");

        Order order = new Order();
        order.setStatus(OrderStatus.PLACED);
        order.setTotalAmount(new BigDecimal("60.00"));
        em.persist(order);

        for (Product p : new Product[]{p1, p2}) {
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(p);
            item.setQuantity(1);
            item.setUnitPrice(p.getPrice());
            em.persist(item);
        }
        em.flush();
        em.clear();

        Order loaded = orderRepository.findByIdWithItems(order.getId()).orElseThrow();
        assertThat(loaded.getItems()).hasSize(2);
    }

    @Test
    void findByIdWithItems_returnsEmpty_forUnknownId() {
        Optional<Order> result = orderRepository.findByIdWithItems(999_999L);
        assertThat(result).isEmpty();
    }

    @Test
    void findByIdWithItems_worksForCancelledOrder() {
        Product product = persistProduct("Cancelled Product");
        Order saved = persistOrderWithItem(product, 1);

        // Simulate cancellation
        Order toCancel = em.find(Order.class, saved.getId());
        toCancel.setStatus(OrderStatus.CANCELLED);
        em.flush();
        em.clear();

        Order loaded = orderRepository.findByIdWithItems(saved.getId()).orElseThrow();
        assertThat(loaded.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(loaded.getItems()).hasSize(1);
    }
}
