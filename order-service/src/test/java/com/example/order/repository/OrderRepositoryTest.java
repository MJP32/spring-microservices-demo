package com.example.order.repository;

import com.example.order.domain.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class OrderRepositoryTest {

    @Autowired private OrderRepository orderRepository;

    @Test
    void findByProductId_returnsOrdersForThatProduct() {
        orderRepository.save(new Order(1L, "Widget",  2, new BigDecimal("20.00"), Instant.now()));
        orderRepository.save(new Order(1L, "Widget",  1, new BigDecimal("10.00"), Instant.now()));
        orderRepository.save(new Order(2L, "Gadget",  5, new BigDecimal("99.95"), Instant.now()));

        List<Order> result = orderRepository.findByProductId(1L);

        assertThat(result).hasSize(2);
    }
}
