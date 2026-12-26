package com.pizza.order;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import io.modelcontextprotocol.modern.server.McpRequestContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

/**
 * The same order logic as in the REST controllers, offered to AI apps through MCP. Our assistant can use it,
 * and so can any other app, for example Claude Code. Nobody has to write these tools a second time.
 *
 * <p>The AI fills in the order number. It never sees the parameter "context", which says who is asking.
 * There is no tool to approve a refund: what doesn't exist can't be called.
 */
@Component
public class OrderMcpTools {

    /** @param note tells the AI in words what happened */
    public record OrderResult(boolean found, String note, List<Order> orders) {
    }

    /** @param note tells the AI in words what happened */
    public record RefundResult(String note, List<Refund> refunds) {
    }

    private static final Logger log = LoggerFactory.getLogger(OrderMcpTools.class);

    private final OrderRepository orders;
    private final RefundService refunds;

    public OrderMcpTools(OrderRepository orders, RefundService refunds) {
        this.orders = orders;
        this.refunds = refunds;
    }

    @McpTool(name = "orderStatus", annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false),
            description = "Status, delay and price of one order of the signed-in customer. The order number looks like ORD-77.")
    public OrderResult orderStatus(McpRequestContext context,
                                   @McpToolParam(description = "The order number, for example ORD-77") String orderNumber) {
        String customer = McpCaller.customer(context);
        String id = normalise(orderNumber);
        log.info("MCP tool orderStatus({}) for {}", id, customer);
        Optional<Order> order = orders.find(id, customer);
        return order.map(found -> new OrderResult(true, "Found", List.of(found)))
                .orElseGet(() -> new OrderResult(false, "No such order for this customer", List.of()));
    }

    @McpTool(name = "myOrders", annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false),
            description = "The latest orders of the signed-in customer, newest first. Use it if the customer gives no order number.")
    public OrderResult myOrders(McpRequestContext context) {
        String customer = McpCaller.customer(context);
        log.info("MCP tool myOrders() for {}", customer);
        List<Order> found = orders.findAll(customer);
        return new OrderResult(!found.isEmpty(), found.isEmpty() ? "This customer has no orders" : "Found", found);
    }

    @McpTool(name = "requestRefund", annotations = @McpAnnotations(destructiveHint = false, idempotentHint = true, openWorldHint = false),
            description = "Asks for a refund of one late order. Use it only if the customer clearly wants money back. A manager decides later.")
    public RefundResult requestRefund(McpRequestContext context,
                                      @McpToolParam(description = "The order number, for example ORD-77") String orderNumber) {
        String customer = McpCaller.customer(context);
        String id = normalise(orderNumber);
        log.info("MCP tool requestRefund({}) for {}", id, customer);
        return refunds.request(id, customer)
                .map(refund -> new RefundResult(refunds.explain(refund), List.of(refund)))
                .orElseGet(() -> new RefundResult("No such order for this customer", List.of()));
    }

    @McpTool(name = "myRefunds", annotations = @McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false),
            description = "The refunds of the signed-in customer and their status, newest first.")
    public RefundResult myRefunds(McpRequestContext context) {
        String customer = McpCaller.customer(context);
        log.info("MCP tool myRefunds() for {}", customer);
        List<Refund> found = refunds.ofCustomer(customer);
        return new RefundResult(found.isEmpty() ? "This customer has no refunds" : refunds.explain(found.getFirst()), found);
    }

    /** "77", "ord-77" and "#77" all become "ORD-77". */
    static String normalise(String text) {
        String value = text == null ? "" : text.strip().toUpperCase(Locale.ROOT).replace("#", "");
        return value.matches("\\d{1,9}") ? "ORD-" + value : value;
    }
}
