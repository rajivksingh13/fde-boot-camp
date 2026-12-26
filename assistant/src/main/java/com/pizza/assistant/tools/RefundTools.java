package com.pizza.assistant.tools;

import java.util.List;

import com.pizza.assistant.login.Person;
import com.pizza.assistant.orders.OrderClient;
import com.pizza.assistant.orders.Refund;
import org.springframework.ai.tool.annotation.Tool;

/**
 * The first tool that changes something. The AI can only ask: the order service checks the rules
 * and the amount, and a manager approves. There is no tool to approve, so the AI can't do it.
 */
public class RefundTools {

    /** @param note tells the AI in words what happened */
    public record Result(String note, List<Refund> refunds) {
    }

    private final OrderClient client;
    private final Person person;
    private final ToolLog log;

    RefundTools(OrderClient client, Person person, ToolLog log) {
        this.client = client;
        this.person = person;
        this.log = log;
    }

    @Tool(description = "Asks for a refund of one late order. Use it only if the customer clearly wants money back. A manager decides later.")
    public Result requestRefund(String orderNumber) {
        String id = OrderTools.normalise(orderNumber);
        log.calledOrders("requestRefund(" + id + ")");
        if (!OrderTools.isValid(id)) {
            return new Result("This is not a valid order number", List.of());
        }
        try {
            return log.fact(client.requestRefund(id, person))
                    .map(refund -> new Result(explain(refund), List.of(refund)))
                    .orElseGet(() -> new Result("No such order for this customer", List.of()));
        } catch (OrderClient.OrdersUnavailable e) {
            return notAvailable(e);
        }
    }

    @Tool(description = "The refunds of the signed-in customer and their status, newest first.")
    public Result myRefunds() {
        log.calledOrders("myRefunds()");
        try {
            List<Refund> refunds = log.fact(client.refunds(person));
            return new Result(refunds.isEmpty() ? "This customer has no refunds" : explain(refunds.getFirst()), refunds);
        } catch (OrderClient.OrdersUnavailable e) {
            return notAvailable(e);
        }
    }

    private Result notAvailable(Exception e) {
        log.unavailable("Order service", e);
        return new Result("The order system does not answer right now. Do not guess.", List.of());
    }

    private static String explain(Refund refund) {
        String what = refund.amountInr() + " rupees for order " + refund.orderId();
        return switch (refund.status()) {
            case "PENDING" -> "The refund of " + what + " waits for a manager. It is not approved yet.";
            case "APPROVED" -> "A manager has approved the refund of " + what + ".";
            case "REJECTED" -> "A manager has rejected the refund of " + what + ".";
            case "NOT_LATE_ENOUGH" -> "No refund: order " + refund.orderId() + " is not 45 minutes late.";
            case "NEEDS_A_PERSON" -> "This refund is too large for the assistant. Please call the store.";
            default -> "The refund status is unknown. Please call the store.";
        };
    }
}
