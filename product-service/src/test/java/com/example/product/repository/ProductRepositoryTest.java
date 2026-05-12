package com.example.product.repository;

import com.example.product.domain.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired private ProductRepository productRepository;

    @Test
    void findByPriceLessThan_returnsOnlyCheaperProducts() {
        productRepository.save(new Product("Cheap",  new BigDecimal("5.00"),   10));
        productRepository.save(new Product("Mid",    new BigDecimal("15.00"),  10));
        productRepository.save(new Product("Pricey", new BigDecimal("100.00"), 10));

        List<Product> cheap = productRepository.findByPriceLessThan(new BigDecimal("20.00"));

        assertThat(cheap)
                .hasSize(2)
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Cheap", "Mid");
    }
}
