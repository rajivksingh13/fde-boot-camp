package com.pizza.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.modern.server.McpRequestContext;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;

class OrderMcpToolsTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final OrderMcpTools tools = new OrderMcpTools(orders, new RefundService(orders, mock(RefundRepository.class), new Staff(Map.of())));

    private static McpRequestContext calledBy(McpTransportContext who) {
        McpRequestContext context = mock(McpRequestContext.class);
        when(context.transportContext()).thenReturn(who);
        return context;
    }

    private final McpRequestContext asha = calledBy(McpTransportContext.create(Map.of("customer", "asha")));

    @Test
    void findsAnOrderOfTheCaller() {
        Order late = new Order("ORD-77", "1 Farmhouse", "ON_THE_WAY", 60, new BigDecimal("300.00"));
        when(orders.find("ORD-77", "asha")).thenReturn(Optional.of(late));

        assertEquals(List.of(late), tools.orderStatus(asha, "77").orders());
    }

    @Test
    void neverShowsAnotherCustomersOrder() {
        when(orders.find("ORD-91", "asha")).thenReturn(Optional.empty());

        assertFalse(tools.orderStatus(asha, "ORD-91").found());
    }

    @Test
    void refusesAnUnknownCaller() {
        assertThrows(IllegalStateException.class, () -> tools.myOrders(calledBy(McpTransportContext.EMPTY)));
    }

    /** If somebody adds a tool, this test asks: should an AI really be able to do that? */
    @Test
    void offersOnlyTheseFourTools() {
        assertEquals(Set.of("orderStatus", "myOrders", "requestRefund", "myRefunds"),
                mcpTools().stream().map(method -> method.getAnnotation(McpTool.class).name()).collect(Collectors.toSet()));
    }

    @Test
    void theAiCanOnlyChooseTheOrderNumber() {
        List<String> parameters = mcpTools().stream()
                .flatMap(method -> Arrays.stream(method.getParameters()))
                .filter(parameter -> parameter.isAnnotationPresent(McpToolParam.class))
                .map(Parameter::getName).distinct().toList();

        assertEquals(List.of("orderNumber"), parameters);
        assertTrue(mcpTools().stream().allMatch(method -> method.getParameterTypes()[0] == McpRequestContext.class));
    }

    private static List<Method> mcpTools() {
        return Arrays.stream(OrderMcpTools.class.getMethods())
                .filter(method -> method.isAnnotationPresent(McpTool.class)).toList();
    }
}
