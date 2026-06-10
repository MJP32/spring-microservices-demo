package com.example.order.service;

import com.example.order.domain.OrderAudit;
import com.example.order.repository.OrderAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Teaching centerpiece for transaction propagation.
 *
 * <p>This is a <b>separate Spring bean</b> on purpose. {@code @Transactional} works through an
 * AOP proxy, and a proxy only intercepts calls that arrive <i>from outside</i> the bean. If you
 * call a {@code @Transactional} method from another method of the <i>same</i> class (via
 * {@code this.}), the proxy is bypassed and the annotation is silently ignored — the dreaded
 * "self-invocation" gotcha. By living in its own bean, every call from {@code OrderService}
 * crosses the proxy boundary and the propagation setting actually takes effect.
 *
 * <p>Each method below uses a different {@link Propagation} mode so you can compare what survives
 * a rollback. See {@code OrderTransactionPropagationTest} for the runnable demonstration.
 */
@Service
public class OrderAuditService {

    private final OrderAuditRepository auditRepository;

    public OrderAuditService(OrderAuditRepository auditRepository) {

        this.auditRepository = auditRepository;
    }

    /**
     * REQUIRES_NEW — suspends the caller's transaction and runs in a brand-new, independent one
     * that commits on its own. Because it has already committed by the time control returns to
     * the caller, this audit row <b>survives even if the caller later rolls back</b>. This is the
     * canonical use case: an audit/log entry that must persist regardless of whether the business
     * operation succeeds.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAttempt(String username, Long productId, String status, String detail) {
        auditRepository.save(new OrderAudit(username, productId, status, detail, Instant.now()));
    }

    /**
     * REQUIRED — the default. Joins the caller's existing transaction (or starts one if none
     * exists). It shares the caller's fate: if the caller rolls back, this row is rolled back
     * too. Shown explicitly here only for contrast with the other two modes.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void recordWithRequired(String username, Long productId, String status, String detail) {
        auditRepository.save(new OrderAudit(username, productId, status, detail, Instant.now()));
    }

    /**
     * NESTED — runs inside the caller's transaction but creates a <b>savepoint</b> first. If this
     * method fails, only its work is rolled back (to the savepoint); the caller can catch the
     * exception and still commit everything done before the savepoint. Note: this requires the
     * transaction manager to allow savepoints — see {@code NestedTransactionConfig}.
     */
    @Transactional(propagation = Propagation.NESTED)
    public void recordWithNested(String username, Long productId, String status, String detail) {
        auditRepository.save(new OrderAudit(username, productId, status, detail, Instant.now()));
    }
}
