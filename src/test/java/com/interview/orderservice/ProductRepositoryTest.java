package com.interview.orderservice;

import com.interview.orderservice.entity.Product;
import com.interview.orderservice.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Repository-layer tests using @DataJpaTest — only the JPA slice is loaded,
 * no web or service layer. Focuses on the custom JPQL mutations that are
 * the concurrency backbone of order placement and cancellation.
 */
@DataJpaTest
class ProductRepositoryTest {

    @Autowired TestEntityManager em;
    @Autowired ProductRepository productRepository;

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Product persist(String name, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(new BigDecimal("10.00"));
        p.setStockQuantity(stock);
        return em.persistFlushFind(p);
    }

    // -------------------------------------------------------------------------
    // decrementStock — the concurrency guard for order placement
    // -------------------------------------------------------------------------

    @Test
    void decrementStock_returnsOne_andReducesStock_whenSufficient() {
        Product p = persist("Ample Widget", 10);

        int affected = productRepository.decrementStock(p.getId(), 3);
        em.clear(); // evict to force re-read from DB

        assertThat(affected).isEqualTo(1);
        assertThat(productRepository.findById(p.getId()).get().getStockQuantity()).isEqualTo(7);
    }

    @Test
    void decrementStock_returnsZero_andLeavesStockUnchanged_whenInsufficient() {
        Product p = persist("Scarce Widget", 2);

        int affected = productRepository.decrementStock(p.getId(), 5);
        em.clear();

        assertThat(affected).isEqualTo(0);
        assertThat(productRepository.findById(p.getId()).get().getStockQuantity()).isEqualTo(2);
    }

    @Test
    void decrementStock_allowsExactStockMatch() {
        Product p = persist("Exact Widget", 4);

        int affected = productRepository.decrementStock(p.getId(), 4);
        em.clear();

        assertThat(affected).isEqualTo(1);
        assertThat(productRepository.findById(p.getId()).get().getStockQuantity()).isEqualTo(0);
    }

    @Test
    void decrementStock_returnsZero_whenStockIsZero() {
        Product p = persist("Empty Widget", 0);

        int affected = productRepository.decrementStock(p.getId(), 1);

        assertThat(affected).isEqualTo(0);
    }

    // -------------------------------------------------------------------------
    // incrementStock — called on order cancellation to restore stock
    // -------------------------------------------------------------------------

    @Test
    void incrementStock_restoresStockToOriginalLevel() {
        Product p = persist("Restockable Widget", 5);
        productRepository.decrementStock(p.getId(), 3); // simulate order placement
        em.clear();

        productRepository.incrementStock(p.getId(), 3); // simulate cancellation
        em.clear();

        assertThat(productRepository.findById(p.getId()).get().getStockQuantity()).isEqualTo(5);
    }

    @Test
    void incrementStock_canExceedOriginalStock() {
        // Ensures the restore is unconditional — no upper-bound check is intended
        Product p = persist("Overflow Widget", 2);
        productRepository.incrementStock(p.getId(), 10);
        em.clear();

        assertThat(productRepository.findById(p.getId()).get().getStockQuantity()).isEqualTo(12);
    }
}
