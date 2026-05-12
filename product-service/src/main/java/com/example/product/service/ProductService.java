package com.example.product.service;

import com.example.product.domain.Product;
import com.example.product.dto.CreateProductRequest;
import com.example.product.exception.ProductNotFoundException;
import com.example.product.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    public Product create(CreateProductRequest request) {
        Product p = new Product(request.name(), request.price(), request.stockQuantity());
        return productRepository.save(p);
    }

    public List<Product> findCheaperThan(BigDecimal threshold) {
        return productRepository.findByPriceLessThan(threshold);
    }
}
