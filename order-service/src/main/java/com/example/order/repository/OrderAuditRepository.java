package com.example.order.repository;

import com.example.order.domain.OrderAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderAuditRepository extends JpaRepository<OrderAudit, Long> {
    List<OrderAudit> findByUsername(String username);
}
