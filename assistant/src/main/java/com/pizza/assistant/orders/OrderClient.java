package com.pizza.assistant.orders;

import java.util.List;
import java.util.Optional;

import com.pizza.assistant.login.Person;

/** How the assistant talks to the order service. It never reads the order tables itself. The person is always the one who is signed in. */
public interface OrderClient {

    Optional<Order> find(String id, Person person);

    /** Newest order first. */
    List<Order> findAll(Person person);

    /** Asks for a refund. Empty if this customer has no such order. */
    Optional<Refund> requestRefund(String orderId, Person person);

    /** Newest refund first. */
    List<Refund> refunds(Person person);

    /** The order service did not answer, or answered with an error. */
    class OrdersUnavailable extends RuntimeException {
        public OrdersUnavailable(Throwable cause) {
            super("Order service is not available", cause);
        }
    }
}
