package com.pizza.assistant.tools;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/** A tool of another system. We write down each call, and we notice if the system doesn't answer. */
record LoggedTool(ToolCallback tool, ToolLog log) implements ToolCallback {

    private static final String NO_ANSWER = "The system does not answer right now. Do not guess.";

    @Override
    public ToolDefinition getToolDefinition() {
        return tool.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return tool.getToolMetadata();
    }

    /** {"orderNumber": "77"} becomes 77, which is easier to read under an answer. */
    private static String values(String json) {
        return json.replaceAll("\"\\w+\"\\s*:", "").replaceAll("[{}\"\\s]", "");
    }

    @Override
    public String call(String input) {
        return call(input, null);
    }

    @Override
    public String call(String input, ToolContext context) {
        log.called(tool.getToolDefinition().name() + "(" + values(input) + ") via MCP");
        try {
            return log.fact(tool.call(input, context));
        } catch (RuntimeException e) {
            log.unavailable("MCP server", e);
            return NO_ANSWER;
        }
    }
}
