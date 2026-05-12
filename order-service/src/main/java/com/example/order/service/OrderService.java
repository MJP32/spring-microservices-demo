package com.example.order.service;

import com.example.order.client.ProductClient;
import com.example.order.client.ProductDto;
import com.example.order.domain.Order;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.exception.OrderNotFoundException;
import com.example.order.exception.ProductServiceUnavailableException;
import com.example.order.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;

    public OrderService(OrderRepository orderRepository, ProductClient productClient) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
    }

    @CircuitBreaker(name = "productService", fallbackMethod = "placeOrderFallback")
    public Order placeOrder(CreateOrderRequest request) {
        ProductDto product = productClient.getProduct(request.productId());
        BigDecimal total = product.price().multiply(BigDecimal.valueOf(request.quantity()));

        Order order = new Order(
                product.id(),
                product.name(),
                request.quantity(),
                total,
                Instant.now());
        return orderRepository.save(order);
    }

    // Fallback signature must match the protected method's, plus a trailing Throwable.
    // Resilience4j routes here whenever placeOrder throws OR the breaker is open.
    @SuppressWarnings("unused")
    private Order placeOrderFallback(CreateOrderRequest request, Throwable t) {
        throw new ProductServiceUnavailableException(
                "Product service unavailable, cannot place order: " + t.getMessage());
    }

    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
