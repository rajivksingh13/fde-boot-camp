package com.pizza.order;

import java.util.Map;

import com.pizza.order.login.Person;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import io.modelcontextprotocol.server.McpTransportContextExtractor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * MCP describes how to call a tool, not who may call it. That part is ours: TokenFilter has already checked the
 * token of the HTTP request, and this class hands the person to the tools.
 */
@Configuration
public class McpCaller {

    private static final String CUSTOMER = "customer";

    @Bean
    McpTransportContextExtractor<ServerRequest> caller() {
        return request -> request.attribute(Person.ATTRIBUTE)
                .map(person -> McpTransportContext.create(Map.of(CUSTOMER, ((Person) person).id())))
                .orElse(McpTransportContext.EMPTY);
    }

    static String customer(McpRequestContext context) {
        if (context.transportContext().get(CUSTOMER) instanceof String customer) {
            return customer;
        }
        throw new IllegalStateException("The caller is unknown");
    }
}
