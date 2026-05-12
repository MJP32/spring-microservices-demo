package com.example.product.service;

import com.example.product.domain.Product;
import com.example.product.dto.CreateProductRequest;
import com.example.product.exception.ProductNotFoundException;
import com.example.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @InjectMocks private ProductService productService;

    @Test
    void findById_returnsProductWhenExists() {
        Product p = new Product("Widget", new BigDecimal("9.99"), 100);
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));

        Product result = productService.findById(1L);

        assertThat(result.getName()).isEqualTo("Widget");
    }

    @Test
    void findById_throwsWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_savesAndReturnsProduct() {
        CreateProductRequest req = new CreateProductRequest("Gadget", new BigDecimal("19.99"), 50);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product created = productService.create(req);

        assertThat(created.getName()).isEqualTo("Gadget");
        assertThat(created.getPrice()).isEqualByComparingTo("19.99");
        verify(productRepository).save(any(Product.class));
    }
}
