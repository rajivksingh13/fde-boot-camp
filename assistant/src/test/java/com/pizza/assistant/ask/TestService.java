package com.pizza.assistant.ask;

import java.time.Duration;
import java.util.Map;

import com.pizza.assistant.TestDocuments;
import com.pizza.assistant.TestOrders;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.mcp.McpOrderTools;
import com.pizza.assistant.model.ModelRouter;
import com.pizza.assistant.model.SafeModels;
import com.pizza.assistant.tools.ToolboxFactory;

/** Builds the assistant for tests: real rules, but no database, no network and no real model. */
final class TestService {

    static final Brands BRANDS = new Brands(Map.of("meera", "Meera's Pizza", "nightowl", "Night Owl Pizza"),
            Map.of("asha", "meera", "mia", "meera", "kiran", "nightowl"), Map.of("ravi", "meera"));

    private TestService() {
    }

    static AskService with(AiModel model, TestOrders orders) {
        return new AskService(BRANDS, new FixedAnswers("10:00 to 23:00"), new AnswerCache(Duration.ofMinutes(10)),
                new ModelRouter(), new SafeModels(model), new ToolboxFactory(orders, new TestDocuments(), (McpOrderTools) null),
                new Conversations(), "test");
    }

    static AskService.Ask ask(String question, String customer, String conversationId) {
        return new AskService.Ask(question, customer, conversationId, true, null);
    }
}
