package com.example.order.config;

import org.springframework.boot.autoconfigure.transaction.TransactionManagerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.orm.jpa.JpaTransactionManager;

/**
 * Enables {@code Propagation.NESTED} (savepoint-based nested transactions).
 *
 * <p>Spring Boot autoconfigures a {@link JpaTransactionManager}, and out of the box it
 * <b>rejects</b> nested transactions — calling a {@code NESTED} method throws
 * {@code NestedTransactionNotSupportedException}. Setting {@code nestedTransactionAllowed=true}
 * tells it to use JDBC savepoints instead, which H2 and Hibernate both support. Without this
 * bean, {@code OrderAuditService.recordWithNested} would fail at runtime.
 */
@Configuration
public class NestedTransactionConfig {

    @Bean
    public TransactionManagerCustomizer<JpaTransactionManager> allowNestedTransactions() {
        return tm -> tm.setNestedTransactionAllowed(true);
    }
}
