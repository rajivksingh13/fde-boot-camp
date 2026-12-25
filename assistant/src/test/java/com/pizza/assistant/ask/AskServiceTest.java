package com.pizza.assistant.ask;

import static com.pizza.assistant.ask.TestService.ask;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.pizza.assistant.TestOrders;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.FakeModel;
import com.pizza.assistant.model.Turn;
import org.junit.jupiter.api.Test;

/** What a list of questions can't show: refunds, memory, privacy and failures. The rest is in questions.txt. */
class AskServiceTest {

    private final TestOrders orders = new TestOrders();

    private AskService with(AiModel model) {
        return TestService.with(model, orders);
    }

    private final AskService service = with(new FakeModel(0));

    @Test
    void recognisesAllergiesInOtherWords() {
        for (String question : List.of("Any peanuts in it?", "My son can't eat gluten", "I am lactose intolerant")) {
            assertEquals("code", service.ask(ask(question, "asha", null)).meta().answeredBy(), question);
        }
    }

    @Test
    void asksForARefundButNeverApprovesIt() {
        Answer result = service.ask(ask("It was late, I want my money back", "asha", null));

        assertEquals(1, orders.requested.size());
        assertTrue(result.answer().contains("waits for a manager"));
        assertTrue(result.meta().toolCalls().contains("requestRefund(ORD-77)"));
    }

    @Test
    void refusesARefundIfTheOrderIsNotLate() {
        Answer result = service.ask(ask("I want a refund", "kiran", null));

        assertTrue(result.answer().contains("No refund"));
        assertTrue(orders.requested.isEmpty());
    }

    @Test
    void aQuestionAboutTheRulesStartsNoRefund() {
        service.ask(ask("What are the refund rules?", "asha", null));

        assertTrue(orders.requested.isEmpty());
    }

    @Test
    void remembersTheOrderOfTheConversation() {
        service.ask(ask("Where is order 77?", "asha", "chat-1"));
        Answer result = service.ask(ask("And how much was it?", "asha", "chat-1"));

        assertEquals(List.of("orderStatus(ORD-77)"), result.meta().toolCalls());
        assertTrue(result.answer().contains("300.00"));
    }

    @Test
    void anotherCustomerNeverGetsTheConversation() {
        Conversations conversations = new Conversations();
        conversations.remember("asha", "chat-1", new Turn("Where is order 77?", "On its way"));

        assertTrue(conversations.history("kiran", "chat-1").isEmpty());
        assertEquals(1, conversations.history("asha", "chat-1").size());
    }

    @Test
    void theModelNeverSeesPersonalData() {
        StringBuilder seen = new StringBuilder();
        AiModel spy = new TestModel(request -> {
            seen.append(request.question());
            return "ok";
        });

        with(spy).ask(ask("Order 77: call +91 98765 43210 or asha@example.com, card 4111 1111 1111 1111", "asha", null));

        assertEquals("Order 77: call [phone] or [email], card [card]", seen.toString());
    }

    @Test
    void doesNotGuessWhenTheOrderServiceIsDown() {
        orders.down = true;

        Answer result = service.ask(ask("Where is order 77?", "asha", null));

        assertEquals("fallback", result.meta().answeredBy());
        assertEquals(AskService.FACTS_MISSING, result.answer());
    }

    @Test
    void staysPoliteWhenTheModelFails() {
        Answer result = with(new TestModel(request -> {
            throw new IllegalStateException("quota exceeded");
        })).ask(ask("Where is my pizza?", "asha", null));

        assertEquals("fallback", result.meta().answeredBy());
        assertEquals(AskService.MODEL_DOWN, result.answer());
        assertFalse(result.answer().contains("quota"));
    }
}
