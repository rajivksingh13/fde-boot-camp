package com.pizza.assistant.mcp;

import java.util.List;

import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Asks the order service, for each question: which tools do you have for this customer? */
@Component
@Profile("tools-mcp")
public class McpOrderTools {

    private static final ThreadLocal<String> CUSTOMER = new ThreadLocal<>();

    private final SyncMcpToolCallbackProvider servers;

    public McpOrderTools(SyncMcpToolCallbackProvider servers) {
        this.servers = servers;
    }

    /** The tools stay bound to this customer. Empty if the order service can't be reached. */
    public List<ToolCallback> forCustomer(String customer) {
        CUSTOMER.set(customer);
        try {
            return List.of(servers.getToolCallbacks());
        } finally {
            CUSTOMER.remove();
        }
    }

    static String currentCustomer() {
        return CUSTOMER.get();
    }
}
