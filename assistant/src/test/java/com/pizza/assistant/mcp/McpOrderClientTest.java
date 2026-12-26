package com.pizza.assistant.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import com.pizza.assistant.TestPeople;
import com.pizza.assistant.login.Person;
import com.pizza.assistant.orders.OrderClient;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import tools.jackson.databind.json.JsonMapper;

class McpOrderClientTest {

    private final Person asha = TestPeople.person("asha");
    private final McpOrderTools tools = mock(McpOrderTools.class);
    private final McpOrderClient client = new McpOrderClient(tools, JsonMapper.builder().build());

    private void orderStatusAnswers(String json) {
        ToolCallback orderStatus = mock(ToolCallback.class);
        when(orderStatus.getToolDefinition()).thenReturn(
                ToolDefinition.builder().name("orderStatus").description("test").inputSchema("{}").build());
        when(orderStatus.call(anyString())).thenReturn("[{\"text\": " + JsonMapper.builder().build().writeValueAsString(json) + "}]");
        when(tools.forPerson(asha)).thenReturn(List.of(orderStatus));
    }

    @Test
    void readsAnOrder() {
        orderStatusAnswers("""
                {"found": true, "note": "Found", "orders": [
                  {"id": "ORD-77", "item": "1 Farmhouse", "status": "ON_THE_WAY", "minutesLate": 60, "totalInr": 300.00}]}""");

        assertEquals(60, client.find("ORD-77", asha).orElseThrow().minutesLate());
    }

    @Test
    void readsNoOrder() {
        orderStatusAnswers("{\"found\": false, \"note\": \"No such order for this customer\", \"orders\": []}");

        assertTrue(client.find("ORD-91", asha).isEmpty());
    }

    @Test
    void saysSoIfTheServerIsNotThere() {
        when(tools.forPerson(asha)).thenReturn(List.of());

        assertThrows(OrderClient.OrdersUnavailable.class, () -> client.findAll(asha));
    }
}
