package com.example.order.service;

import com.example.order.client.ProductClient;
import com.example.order.client.ProductDto;
import com.example.order.domain.Order;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.exception.OrderNotFoundException;
import com.example.order.exception.ProductServiceUnavailableException;
import com.example.order.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final OrderAuditService auditService;

    public OrderService(OrderRepository orderRepository, ProductClient productClient,
                        OrderAuditService auditService) {
        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.auditService = auditService;
    }

    // 401/403 from product-service are policy decisions, not availability problems;
    // they're added to the breaker's ignore-exceptions list in application.yml so they
    // surface to the caller instead of tripping the circuit.
    @CircuitBreaker(name = "productService", fallbackMethod = "placeOrderFallback")
    @Transactional
    public Order placeOrder(CreateOrderRequest request) {
        ProductDto product = productClient.getProduct(request.productId());
        BigDecimal total = product.price().multiply(BigDecimal.valueOf(request.quantity()));

        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        // Audit the attempt in a SEPARATE (REQUIRES_NEW) transaction. It commits immediately and
        // independently, so the attempt is recorded even if the order save below fails and this
        // method's transaction rolls back. (Self-invocation would defeat this — that's why the
        // call goes through the injected auditService bean, not a method on `this`.)
        // See OrderTransactionPropagationTest for the rollback-survival demonstration.
        auditService.recordAttempt(username, product.id(), "ATTEMPT",
                "qty=" + request.quantity());

        Order order = new Order(
                username,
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

    @Transactional(readOnly = true)
    public List<Order> findAll() {

        return orderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }
}
