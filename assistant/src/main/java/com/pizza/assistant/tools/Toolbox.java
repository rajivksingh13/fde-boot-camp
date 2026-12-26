package com.pizza.assistant.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.springframework.ai.tool.ToolCallback;

/**
 * Everything the AI may do for one question of one person. To give the AI a new ability, write a class with a
 * {@code @Tool} method and add it here, or add an {@code @McpTool} to the order service.
 *
 * @param shared the tools that the order service offers through MCP; empty with ORDER_TOOLS=rest
 */
public record Toolbox(OrderTools orders, RefundTools refunds, DocumentTools documents,
                      Supplier<List<ToolCallback>> shared, ToolLog log) {

    /** What a real model gets: the shared tools if there are any, or else our own. */
    public Object[] forModel() {
        List<Object> tools = new ArrayList<>();
        shared.get().forEach(tool -> tools.add(new LoggedTool(tool, log)));
        if (tools.isEmpty()) {
            tools.add(orders);
            tools.add(refunds);
        }
        tools.add(documents);
        return tools.toArray();
    }
}
