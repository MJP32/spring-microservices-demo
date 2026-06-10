package com.example.order.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Audit trail of order attempts. Written by {@code OrderAuditService} to demonstrate
 * transaction propagation: with {@code REQUIRES_NEW}, an audit row commits in its own
 * transaction and therefore survives even when the surrounding order transaction rolls back.
 */
@Entity
@Table(name = "order_audit")
public class OrderAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private Long productId;

    // ATTEMPT / SUCCESS / FAILED
    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String detail;

    @Column(nullable = false)
    private Instant createdAt;

    protected OrderAudit() {}

    public OrderAudit(String username, Long productId, String status, String detail, Instant createdAt) {
        this.username = username;
        this.productId = productId;
        this.status = status;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public Long getProductId() { return productId; }
    public String getStatus() { return status; }
    public String getDetail() { return detail; }
    public Instant getCreatedAt() { return createdAt; }
}
