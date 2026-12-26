package com.pizza.assistant.mcp;

import java.util.List;

import com.pizza.assistant.login.Person;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Asks the order service, for each question: which tools do you have for this person? */
@Component
@Profile("tools-mcp")
public class McpOrderTools {

    private static final ThreadLocal<Person> PERSON = new ThreadLocal<>();

    private final SyncMcpToolCallbackProvider servers;

    public McpOrderTools(SyncMcpToolCallbackProvider servers) {
        this.servers = servers;
    }

    /** The tools stay bound to this person. Empty if the order service can't be reached. */
    public List<ToolCallback> forPerson(Person person) {
        PERSON.set(person);
        try {
            return List.of(servers.getToolCallbacks());
        } finally {
            PERSON.remove();
        }
    }

    static Person currentPerson() {
        return PERSON.get();
    }
}
