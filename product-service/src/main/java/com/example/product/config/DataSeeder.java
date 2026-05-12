package com.example.product.config;

import com.example.product.domain.Product;
import com.example.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;

@Configuration
@Profile("!test")
public class DataSeeder {

    @Bean
    CommandLineRunner seedProducts(ProductRepository repo) {
        return args -> {
            if (repo.count() > 0) return;
            repo.save(new Product("Mechanical Keyboard", new BigDecimal("129.99"), 25));
            repo.save(new Product("Ergonomic Mouse",     new BigDecimal("59.99"),  40));
            repo.save(new Product("4K Monitor",          new BigDecimal("449.00"), 12));
            repo.save(new Product("USB-C Hub",           new BigDecimal("39.99"),  100));
            repo.save(new Product("Standing Desk Mat",   new BigDecimal("79.50"),  30));
        };
    }
}
