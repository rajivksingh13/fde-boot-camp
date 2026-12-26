package com.pizza.assistant;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.pizza.assistant.login.Person;
import com.pizza.assistant.orders.Order;
import com.pizza.assistant.orders.OrderClient;
import com.pizza.assistant.orders.Refund;

/** The order service for tests: two customers in memory, and a switch to turn it off. */
public class TestOrders implements OrderClient {

    public boolean down;
    /** How often somebody asked for orders. */
    public int asked;

    /** Every refund that the assistant asked for. */
    public final List<Refund> requested = new ArrayList<>();

    private final Order asha = new Order("ORD-77", "1 Farmhouse", "ON_THE_WAY", 60, new BigDecimal("300.00"));
    private final Order kiran = new Order("ORD-91", "2 Vegan Garden", "BAKING", 0, new BigDecimal("640.00"));

    @Override
    public Optional<Order> find(String id, Person person) {
        return findAll(person).stream().filter(order -> order.id().equals(id)).findFirst();
    }

    @Override
    public List<Order> findAll(Person person) {
        asked++;
        if (down) {
            throw new OrdersUnavailable(new RuntimeException("connection refused"));
        }
        return switch (person.id()) {
            case "asha" -> List.of(asha);
            case "kiran" -> List.of(kiran);
            default -> List.of();
        };
    }

    @Override
    public Optional<Refund> requestRefund(String orderId, Person person) {
        return find(orderId, person).map(order -> {
            if (order.minutesLate() < 45) {
                return new Refund(null, orderId, BigDecimal.ZERO, "NOT_LATE_ENOUGH");
            }
            Refund refund = new Refund(1L, orderId, new BigDecimal("150.00"), "PENDING");
            requested.add(refund);
            return refund;
        });
    }

    @Override
    public List<Refund> refunds(Person person) {
        return person.id().equals("asha") ? List.copyOf(requested) : List.of();
    }
}
