package com.pizza.assistant.orders;

import java.util.List;
import java.util.Optional;

/** How the assistant talks to the order service. It never reads the order tables itself. */
public interface OrderClient {

    Optional<Order> find(String id, String customer);

    /** Newest order first. */
    List<Order> findAll(String customer);

    /** Asks for a refund. Empty if this customer has no such order. */
    Optional<Refund> requestRefund(String orderId, String customer);

    /** Newest refund first. */
    List<Refund> refunds(String customer);

    /** The order service did not answer, or answered with an error. */
    class OrdersUnavailable extends RuntimeException {
        public OrdersUnavailable(Throwable cause) {
            super("Order service is not available", cause);
        }
    }
}
