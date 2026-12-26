package com.pizza.assistant.ask;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import com.pizza.assistant.TestDocuments;
import com.pizza.assistant.TestOrders;
import com.pizza.assistant.TestPeople;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.guard.InputGuard;
import com.pizza.assistant.guard.OutputGuard;
import com.pizza.assistant.mcp.McpOrderTools;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.FakeModel;
import com.pizza.assistant.model.ModelRouter;
import com.pizza.assistant.model.SafeModels;
import com.pizza.assistant.tools.ToolboxFactory;
import org.springframework.core.io.ClassPathResource;

/** Builds the assistant for tests: real rules, but no database, no network and no real model. */
final class TestService {

    static final Brands BRANDS = new Brands(Map.of("meera", "Meera's Pizza", "nightowl", "Night Owl Pizza"));

    private TestService() {
    }

    static String prompt(String version) {
        try {
            return new ClassPathResource("prompts/assistant-" + version + ".txt").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static FakeModel fake(String promptVersion) {
        return new FakeModel(0, prompt(promptVersion));
    }

    static AskService with(AiModel model, TestOrders orders) {
        return with(model, orders, new AnswerCache(Duration.ofMinutes(10)));
    }

    static AskService with(AiModel model, TestOrders orders, AnswerCache cache) {
        return new AskService(BRANDS, new FixedAnswers("10:00 to 23:00"), new InputGuard(), outputGuard(),
                cache,
                new ModelRouter(), new SafeModels(model), new ToolboxFactory(orders, new TestDocuments(), (McpOrderTools) null),
                new Conversations(), "test", "v4");
    }

    static OutputGuard outputGuard() {
        try {
            return new OutputGuard(new ClassPathResource("prompts/assistant-v4.txt"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static AskService.Ask ask(String question, String customer, String conversationId) {
        return new AskService.Ask(question, TestPeople.person(customer), conversationId, true, null);
    }
}
