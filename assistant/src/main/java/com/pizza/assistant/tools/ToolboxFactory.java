package com.pizza.assistant.tools;

import java.util.List;

import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.login.Person;
import com.pizza.assistant.mcp.McpOrderTools;
import com.pizza.assistant.orders.OrderClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Packs a new toolbox for each question. */
@Component
public class ToolboxFactory {

    private final OrderClient orders;
    private final Documents documents;
    private final McpOrderTools mcp;

    @Autowired
    public ToolboxFactory(OrderClient orders, Documents documents, ObjectProvider<McpOrderTools> mcp) {
        this(orders, documents, mcp.getIfAvailable());
    }

    /** @param mcp null with ORDER_TOOLS=rest */
    public ToolboxFactory(OrderClient orders, Documents documents, McpOrderTools mcp) {
        this.orders = orders;
        this.documents = documents;
        this.mcp = mcp;
    }

    public Toolbox forPerson(Person person, Reader reader) {
        ToolLog log = new ToolLog(mcp == null ? "" : " via MCP");
        return new Toolbox(
                new OrderTools(orders, person, log),
                new RefundTools(orders, person, log),
                new DocumentTools(documents, reader, log),
                () -> mcp == null ? List.of() : mcp.forPerson(person),
                log);
    }
}
