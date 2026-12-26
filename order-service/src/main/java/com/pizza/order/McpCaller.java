package com.pizza.order;

import java.util.Map;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.server.McpTransportContextExtractor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * MCP describes how to call a tool, not who may call it. That part is ours: this class takes the customer from the
 * HTTP request and hands it to the tools. X-Customer is a stand-in, on Day 3 a signed token replaces it.
 */
@Configuration
public class McpCaller {

    private static final String CUSTOMER = "customer";

    @Bean
    McpTransportContextExtractor<ServerRequest> caller() {
        return request -> {
            String customer = request.headers().firstHeader("X-Customer");
            return customer == null || customer.isBlank()
                    ? McpTransportContext.EMPTY
                    : McpTransportContext.create(Map.of(CUSTOMER, customer));
        };
    }

    static String customer(McpRequestContext context) {
        if (context.transportContext().get(CUSTOMER) instanceof String customer) {
            return customer;
        }
        throw new IllegalStateException("The caller is unknown. Send the header X-Customer.");
    }
}
