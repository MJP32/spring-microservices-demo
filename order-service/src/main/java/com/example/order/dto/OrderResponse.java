package com.example.order.dto;

import com.example.order.domain.Order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        Long productId,
        String productName,
        Integer quantity,
        BigDecimal totalPrice,
        Instant createdAt) {

    public static OrderResponse from(Order o) {
        return new OrderResponse(
                o.getId(), o.getProductId(), o.getProductName(),
                o.getQuantity(), o.getTotalPrice(), o.getCreatedAt());
    }
}
