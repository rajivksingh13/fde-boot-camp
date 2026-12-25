package com.pizza.assistant.ask;

import java.time.Duration;
import java.util.Map;

import com.pizza.assistant.TestDocuments;
import com.pizza.assistant.TestOrders;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.ModelRouter;

/** Builds the assistant for tests: real rules, but no database, no network and no real model. */
final class TestService {

    static final Brands BRANDS = new Brands(Map.of("meera", "Meera's Pizza", "nightowl", "Night Owl Pizza"),
            Map.of("asha", "meera", "ravi", "meera", "kiran", "nightowl"));

    private TestService() {
    }

    static AskService with(AiModel model, TestOrders orders) {
        return new AskService(BRANDS, new FixedAnswers("10:00 to 23:00"), new AnswerCache(Duration.ofMinutes(10)),
                new ModelRouter(), model, orders, new TestDocuments(), new Conversations());
    }

    static AskService.Ask ask(String question, String customer, String conversationId) {
        return new AskService.Ask(question, customer, conversationId, true, null);
    }
}
