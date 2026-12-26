package com.pizza.assistant.mcp;

import java.util.HashMap;
import java.util.Map;

import com.pizza.assistant.RequestIdFilter;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import org.slf4j.MDC;
import org.springframework.ai.mcp.customizer.McpClientCustomizer;
import org.springframework.ai.mcp.modern.client.McpModernToolNamePrefixGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Tells the MCP server who is asking. Spring AI builds a new client for each question. At that moment we note the
 * customer, and later each call of this client carries it as a header. The model has no influence on it.
 */
@Configuration
@Profile("tools-mcp")
public class McpConfig {

    @Bean
    McpClientCustomizer<McpClient.SyncBuilder> rememberTheCaller() {
        return (connection, client) -> {
            Map<String, Object> headers = new HashMap<>();
            putIfKnown(headers, "X-Customer", McpOrderTools.currentCustomer());
            putIfKnown(headers, RequestIdFilter.HEADER, MDC.get(RequestIdFilter.KEY));
            McpTransportContext caller = McpTransportContext.create(headers);
            client.transportContextProvider(() -> caller);
        };
    }

    /** X-Customer is a stand-in. On Day 3, a token for exactly this customer is sent instead. */
    @Bean
    McpHttpRequestCustomizer sendTheCaller() {
        return McpHttpRequestCustomizer.fromSync((request, headers, context) -> {
            for (String name : new String[] {"X-Customer", RequestIdFilter.HEADER}) {
                if (context.get(name) instanceof String value) {
                    headers.set(name, value);
                }
            }
        });
    }

    /** Keeps the names that the order service gives its tools. By default they become "orders_orderStatus". */
    @Bean
    McpModernToolNamePrefixGenerator keepTheNames() {
        return McpModernToolNamePrefixGenerator.noPrefix();
    }

    private static void putIfKnown(Map<String, Object> headers, String name, String value) {
        if (value != null) {
            headers.put(name, value);
        }
    }
}
