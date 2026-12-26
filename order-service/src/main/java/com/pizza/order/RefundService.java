package com.pizza.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import com.pizza.order.login.Person;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The refund rules. They are here in Java and not in a prompt, so no clever message can change them.
 * The AI may ask for a refund. This class decides the amount, and a manager decides if it is paid.
 */
@Service
public class RefundService {

    static final int MINUTES_LATE = 45;
    static final BigDecimal SHARE = new BigDecimal("0.50");
    static final BigDecimal LIMIT = new BigDecimal("500");

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final OrderRepository orders;
    private final RefundRepository refunds;

    public RefundService(OrderRepository orders, RefundRepository refunds) {
        this.orders = orders;
        this.refunds = refunds;
    }

    /** @return empty if this customer has no such order */
    public Optional<Refund> request(String orderId, String customer) {
        return orders.find(orderId, customer).map(order -> {
            Optional<Refund> existing = refunds.findByOrder(orderId);
            if (existing.isPresent()) {
                return existing.get();
            }
            if (order.minutesLate() < MINUTES_LATE) {
                return new Refund(null, orderId, BigDecimal.ZERO, "NOT_LATE_ENOUGH");
            }
            BigDecimal amount = order.totalInr().multiply(SHARE).setScale(2, RoundingMode.HALF_UP);
            if (amount.compareTo(LIMIT) > 0) {
                return new Refund(null, orderId, amount, "NEEDS_A_PERSON");
            }
            refunds.create(orderId, amount);
            log.info("Refund of {} rupees for {} waits for a manager", amount, orderId);
            return refunds.findByOrder(orderId).orElseThrow();
        });
    }

    /** The status in words, so that an AI doesn't have to interpret it. */
    public String explain(Refund refund) {
        String what = refund.amountInr() + " rupees for order " + refund.orderId();
        return switch (refund.status()) {
            case "PENDING" -> "The refund of " + what + " waits for a manager. It is not approved yet.";
            case "APPROVED" -> "A manager has approved the refund of " + what + ".";
            case "REJECTED" -> "A manager has rejected the refund of " + what + ".";
            case "NOT_LATE_ENOUGH" -> "No refund: order " + refund.orderId() + " is not " + MINUTES_LATE + " minutes late.";
            case "NEEDS_A_PERSON" -> "This refund is too large for the assistant. Please call the store.";
            default -> "The refund status is unknown. Please call the store.";
        };
    }

    public List<Refund> ofCustomer(String customer) {
        return refunds.findAll(customer);
    }

    /** Only for a manager, and only the refunds of the own brand. */
    public List<Refund> pending(Person manager) {
        manager.mustBeManager();
        return refunds.findPending(manager.brand());
    }

    public boolean decide(long id, boolean approve, Person manager) {
        manager.mustBeManager();
        boolean done = refunds.decide(id, approve ? "APPROVED" : "REJECTED", manager.id(), manager.brand());
        log.info("Refund {}: approve={} by {}, changed={}", id, approve, manager.id(), done);
        return done;
    }
}
