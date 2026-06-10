package com.example.order.service;

import com.example.order.client.ProductClient;
import com.example.order.client.ProductDto;
import com.example.order.domain.Order;
import com.example.order.dto.CreateOrderRequest;
import com.example.order.exception.OrderNotFoundException;
import com.example.order.repository.OrderRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductClient productClient;
    @Mock private OrderAuditService auditService;
    @InjectMocks private OrderService orderService;

    @BeforeEach
    void setAuth() {
        var auth = new UsernamePasswordAuthenticationToken(
                "alice", null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void clearAuth() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void placeOrder_computesTotalAndPersistsWithUsername() {
        ProductDto product = new ProductDto(1L, "Widget", new BigDecimal("10.00"), 100);
        when(productClient.getProduct(1L)).thenReturn(product);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order order = orderService.placeOrder(new CreateOrderRequest(1L, 3));

        assertThat(order.getUsername()).isEqualTo("alice");
        assertThat(order.getProductName()).isEqualTo("Widget");
        assertThat(order.getQuantity()).isEqualTo(3);
        assertThat(order.getTotalPrice()).isEqualByComparingTo("30.00");
        verify(orderRepository).save(any(Order.class));
        // The attempt is audited in its own (REQUIRES_NEW) transaction before the order is saved.
        verify(auditService).recordAttempt(eq("alice"), eq(1L), eq("ATTEMPT"), any());
    }

    @Test
    void placeOrder_propagatesFeignFailure_circuitBreakerInactiveInUnitTest() {
        // In a pure unit test the @CircuitBreaker AOP proxy is not active,
        // so the underlying exception propagates. Fallback behavior is verified
        // end-to-end in ProductClientIntegrationTest.
        when(productClient.getProduct(1L)).thenThrow(new RuntimeException("connection refused"));

        assertThatThrownBy(() -> orderService.placeOrder(new CreateOrderRequest(1L, 3)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("connection refused");
    }

    @Test
    void findById_throwsWhenMissing() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(99L))
                .isInstanceOf(OrderNotFoundException.class);
    }
}
