package com.example.order.service;

import com.example.order.domain.Order;
import com.example.order.domain.OrderAudit;
import com.example.order.repository.OrderAuditRepository;
import com.example.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;

/**
 * Runnable demonstration of the three practical {@link Propagation} levels. Each test triggers a
 * rollback and then asserts <b>what survived</b> — that's where propagation becomes visible.
 * Run with {@code spring.jpa.show-sql: true} and watch the console for the BEGIN/COMMIT/ROLLBACK
 * boundaries that explain each outcome.
 *
 * <p>Note these test methods are deliberately NOT {@code @Transactional} — they call the demo
 * beans and then read the <i>committed</i> database state through the repositories.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(OrderTransactionPropagationTest.DemoConfig.class)
class OrderTransactionPropagationTest {

    @Autowired private TxDemoService demo;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderAuditRepository auditRepository;

    @BeforeEach
    void clean() {
        orderRepository.deleteAll();
        auditRepository.deleteAll();
    }

    @Test
    void requiresNew_auditSurvivesCallerRollback() {
        // Outer transaction saves an order, writes an audit row via REQUIRES_NEW, then blows up.
        assertThatThrownBy(() -> demo.requiresNewThenFail("alice", 1L))
                .isInstanceOf(IllegalStateException.class);

        // The order was rolled back with the outer transaction...
        assertThat(orderRepository.count()).isZero();
        // ...but the audit committed in its OWN transaction, so it survives the rollback.
        assertThat(auditRepository.count()).isEqualTo(1);
    }

    @Test
    void required_auditRolledBackWithCaller() {
        // Same shape, but the audit joins the caller's transaction (REQUIRED, the default).
        assertThatThrownBy(() -> demo.requiredThenFail("alice", 1L))
                .isInstanceOf(IllegalStateException.class);

        // Sharing one transaction means they share one fate: everything rolls back.
        assertThat(orderRepository.count()).isZero();
        assertThat(auditRepository.count()).isZero();
    }

    @Test
    void nested_innerRollsBackToSavepoint_outerCommits() {
        // The nested audit save fails, but the outer transaction CATCHES it and commits.
        demo.nestedInnerFailsButOuterSurvives("alice", 1L);

        // The outer order work survived...
        assertThat(orderRepository.count()).isEqualTo(1);
        // ...and only the nested audit was rolled back (to its savepoint).
        assertThat(auditRepository.count()).isZero();
    }

    // --- Demo beans -----------------------------------------------------------------------------
    // These are separate Spring beans so calls cross the AOP proxy boundary and @Transactional
    // actually takes effect (calling a @Transactional method on `this` would be ignored).

    @TestConfiguration
    static class DemoConfig {
        @Bean
        TxDemoService txDemoService(OrderRepository orderRepository,
                                    OrderAuditService auditService,
                                    NestedFailingAudit nestedFailingAudit) {
            return new TxDemoService(orderRepository, auditService, nestedFailingAudit);
        }

        @Bean
        NestedFailingAudit nestedFailingAudit(OrderAuditRepository auditRepository) {
            return new NestedFailingAudit(auditRepository);
        }
    }

    /** Orchestrators that own the OUTER transaction in each scenario. */
    static class TxDemoService {
        private final OrderRepository orderRepository;
        private final OrderAuditService auditService;
        private final NestedFailingAudit nestedFailingAudit;

        TxDemoService(OrderRepository orderRepository, OrderAuditService auditService,
                      NestedFailingAudit nestedFailingAudit) {
            this.orderRepository = orderRepository;
            this.auditService = auditService;
            this.nestedFailingAudit = nestedFailingAudit;
        }

        @Transactional
        public void requiresNewThenFail(String username, Long productId) {
            orderRepository.save(newOrder(username, productId));
            auditService.recordAttempt(username, productId, "ATTEMPT", "requires_new demo");
            throw new IllegalStateException("outer boom");
        }

        @Transactional
        public void requiredThenFail(String username, Long productId) {
            orderRepository.save(newOrder(username, productId));
            auditService.recordWithRequired(username, productId, "ATTEMPT", "required demo");
            throw new IllegalStateException("outer boom");
        }

        @Transactional
        public void nestedInnerFailsButOuterSurvives(String username, Long productId) {
            orderRepository.save(newOrder(username, productId)); // outer work, before the savepoint
            try {
                nestedFailingAudit.saveThenFail(username, productId);
            } catch (RuntimeException expected) {
                // Swallow: the NESTED savepoint already undid the audit insert, and because the
                // exception is caught here the outer transaction is free to commit its own work.
            }
        }

        private static Order newOrder(String username, Long productId) {
            return new Order(username, productId, "Widget", 1, new BigDecimal("10.00"), Instant.now());
        }
    }

    /** A NESTED audit write that fails after saving — to show savepoint rollback. */
    static class NestedFailingAudit {
        private final OrderAuditRepository auditRepository;

        NestedFailingAudit(OrderAuditRepository auditRepository) {
            this.auditRepository = auditRepository;
        }

        @Transactional(propagation = Propagation.NESTED)
        public void saveThenFail(String username, Long productId) {
            // saveAndFlush pushes the INSERT to the DB inside the savepoint, so the savepoint
            // rollback can actually undo it.
            auditRepository.saveAndFlush(
                    new OrderAudit(username, productId, "FAILED", "nested demo", Instant.now()));
            throw new IllegalStateException("nested boom");
        }
    }
}
