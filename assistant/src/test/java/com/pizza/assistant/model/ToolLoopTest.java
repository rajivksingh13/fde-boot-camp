package com.pizza.assistant.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.List;

import com.pizza.assistant.TestDocuments;
import com.pizza.assistant.TestOrders;
import com.pizza.assistant.TestPeople;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.mcp.McpOrderTools;
import com.pizza.assistant.tools.ToolConfig;
import com.pizza.assistant.tools.ToolLog;
import com.pizza.assistant.tools.Toolbox;
import com.pizza.assistant.tools.ToolboxFactory;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.core.io.ByteArrayResource;
import reactor.core.publisher.Flux;

/** The real tool loop of Spring AI, with a model that always asks for the same tool. */
class ToolLoopTest {

    private static class RunsInCircles implements ChatModel {

        int asked;

        @Override
        public ChatResponse call(Prompt prompt) {
            asked++;
            return new ChatResponse(List.of(new Generation(AssistantMessage.builder().content("")
                    .toolCalls(List.of(new AssistantMessage.ToolCall("call-" + asked, "function", "myOrders", "{}"))).build())));
        }

        /** Like the options of Gemini: they say that this model can use tools. */
        @Override
        public ChatOptions getOptions() {
            return ToolCallingChatOptions.builder().build();
        }

        @Override
        public Flux<ChatResponse> stream(Prompt prompt) {
            return Flux.defer(() -> Flux.just(call(prompt)));
        }
    }

    @Test
    void ourLimitEndsTheLoop() {
        RunsInCircles google = new RunsInCircles();
        TestOrders orders = new TestOrders();
        ChatClient.Builder builder = ChatClient.builder(google, ObservationRegistry.NOOP, null, null,
                ToolCallingAdvisor.builder().toolCallingManager(DefaultToolCallingManager.builder()
                        .toolExecutionExceptionProcessor(new ToolConfig().stopAfterTooManyCalls()).build()));
        GeminiModel gemini = new GeminiModel(builder, new ByteArrayResource("You work for {brand}, with {person}".getBytes()),
                new ByteArrayResource("Sort".getBytes()), "light", "strong", Duration.ofSeconds(10));
        Toolbox tools = new ToolboxFactory(orders, new TestDocuments(), (McpOrderTools) null)
                .forPerson(TestPeople.person("asha"), new Reader("meera", false));
        SafeModels models = new SafeModels(gemini);

        assertThrows(ToolLog.TooManyCalls.class, () -> models.call(
                new AiModel.Request("Where is my pizza?", "Meera's Pizza", "a customer", List.of(), Level.LIGHT, tools), null));

        assertEquals(ToolLog.MAX_CALLS, orders.asked);
        assertEquals(ToolLog.MAX_CALLS + 1, google.asked); // the ninth wish is refused, and the strong model isn't asked
        assertEquals("works, breaker CLOSED", models.states().get("light"));
    }
}
