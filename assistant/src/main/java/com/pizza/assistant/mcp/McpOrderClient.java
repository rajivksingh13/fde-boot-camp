package com.pizza.assistant.mcp;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.pizza.assistant.login.Person;
import com.pizza.assistant.orders.Order;
import com.pizza.assistant.orders.OrderClient;
import com.pizza.assistant.orders.Refund;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lets our own Java code, such as the fake model, use the MCP tools too.
 * A real model doesn't need this class: it reads the list of tools and calls them by itself.
 */
@Component
@Profile("tools-mcp")
public class McpOrderClient implements OrderClient {

    private record Orders(List<Order> orders) {
    }

    private record Refunds(List<Refund> refunds) {
    }

    private final McpOrderTools tools;
    private final JsonMapper json;

    public McpOrderClient(McpOrderTools tools, JsonMapper json) {
        this.tools = tools;
        this.json = json;
    }

    @Override
    public Optional<Order> find(String id, Person person) {
        return call("orderStatus", Map.of("orderNumber", id), person, Orders.class).orders().stream().findFirst();
    }

    @Override
    public List<Order> findAll(Person person) {
        return call("myOrders", Map.of(), person, Orders.class).orders();
    }

    @Override
    public Optional<Refund> requestRefund(String orderId, Person person) {
        return call("requestRefund", Map.of("orderNumber", orderId), person, Refunds.class).refunds().stream().findFirst();
    }

    @Override
    public List<Refund> refunds(Person person) {
        return call("myRefunds", Map.of(), person, Refunds.class).refunds();
    }

    /** The answer of a tool is a list of parts. Our tools return one part, and its text is JSON. */
    private <T> T call(String tool, Map<String, String> input, Person person, Class<T> type) {
        try {
            String answer = tools.forPerson(person).stream()
                    .filter(callback -> callback.getToolDefinition().name().equals(tool))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("The MCP server doesn't offer " + tool))
                    .call(json.writeValueAsString(input));
            JsonNode parts = json.readTree(answer);
            return json.readValue(parts.get(0).get("text").asString(), type);
        } catch (RuntimeException e) {
            throw new OrdersUnavailable(e);
        }
    }
}
