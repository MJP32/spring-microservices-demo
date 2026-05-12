package com.example.order.client;

import java.math.BigDecimal;

// Duplicated intentionally: Order Service must not depend on Product Service's entity.
// If Product Service evolves its internal model, this DTO is the contract boundary.
public record ProductDto(Long id, String name, BigDecimal price, Integer stockQuantity) {}
