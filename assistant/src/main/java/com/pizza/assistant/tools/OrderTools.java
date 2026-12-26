package com.pizza.assistant.tools;

import java.util.List;
import java.util.Locale;

import com.pizza.assistant.login.Person;
import com.pizza.assistant.orders.Order;
import com.pizza.assistant.orders.OrderClient;
import org.springframework.ai.tool.annotation.Tool;

/**
 * Reads orders of the customer who is asking. The AI chooses the order number, but it can
 * never choose the customer, because the customer is not a parameter of any tool.
 */
public class OrderTools {

    /** @param note tells the AI in words what happened */
    public record Result(boolean found, String note, List<Order> orders) {
    }

    private final OrderClient client;
    private final Person person;
    private final ToolLog log;

    OrderTools(OrderClient client, Person person, ToolLog log) {
        this.client = client;
        this.person = person;
        this.log = log;
    }

    @Tool(description = "Status, delay and price of one order of the signed-in customer. The order number looks like ORD-77.")
    public Result orderStatus(String orderNumber) {
        String id = normalise(orderNumber);
        log.calledOrders("orderStatus(" + id + ")");
        if (!isValid(id)) {
            return new Result(false, "This is not a valid order number", List.of());
        }
        try {
            return log.fact(client.find(id, person))
                    .map(order -> new Result(true, "Found", List.of(order)))
                    .orElseGet(() -> new Result(false, "No such order for this customer", List.of()));
        } catch (OrderClient.OrdersUnavailable e) {
            return notAvailable(e);
        }
    }

    @Tool(description = "The latest orders of the signed-in customer, newest first. Use it if the customer gives no order number.")
    public Result myOrders() {
        log.calledOrders("myOrders()");
        try {
            List<Order> orders = log.fact(client.findAll(person));
            return new Result(!orders.isEmpty(), orders.isEmpty() ? "This customer has no orders" : "Found", orders);
        } catch (OrderClient.OrdersUnavailable e) {
            return notAvailable(e);
        }
    }

    private Result notAvailable(Exception e) {
        log.unavailable("Order service", e);
        return new Result(false, "The order system does not answer right now. Do not guess.", List.of());
    }

    /** "77", "ord-77" and "#77" all become "ORD-77". */
    static String normalise(String text) {
        String value = text == null ? "" : text.strip().toUpperCase(Locale.ROOT).replace("#", "");
        return value.matches("\\d{1,9}") ? "ORD-" + value : value;
    }

    static boolean isValid(String id) {
        return id.matches("ORD-\\d{1,9}");
    }
}
