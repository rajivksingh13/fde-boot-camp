package com.pizza.assistant.model;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** The real models, through Spring AI. Active only with the profile "gemini". */
@Component
@Profile("gemini")
public class GeminiModel implements AiModel {

    private final ChatClient chat;
    private final ChatClient sorter;
    private final String lightModel;
    private final String strongModel;
    private final Duration longestAnswer;

    public GeminiModel(ChatClient.Builder builder,
                       @Value("classpath:prompts/assistant-${assistant.prompt}.txt") Resource rules,
                       @Value("classpath:prompts/complaints-v1.txt") Resource sorting,
                       @Value("${assistant.models.light}") String lightModel,
                       @Value("${assistant.models.strong}") String strongModel,
                       @Value("${assistant.models.longest-answer}") Duration longestAnswer) {
        this.sorter = builder.clone().defaultSystem(sorting, StandardCharsets.UTF_8).build();
        this.chat = builder.clone().defaultSystem(rules, StandardCharsets.UTF_8).build();
        this.lightModel = lightModel;
        this.strongModel = strongModel;
        this.longestAnswer = longestAnswer;
    }

    @Override
    public Reply answer(Request request) {
        return stream(request, text -> { }); // the same way, so the same time limit
    }

    @Override
    public Reply stream(Request request, Consumer<String> onText) {
        StringBuilder text = new StringBuilder();
        AtomicReference<ChatResponse> last = new AtomicReference<>();
        prepare(request).stream().chatResponse()
                .doOnNext(part -> {
                    last.set(part);
                    String piece = textOf(part);
                    if (!piece.isEmpty()) {
                        text.append(piece);
                        onText.accept(piece);
                    }
                })
                .blockLast(longestAnswer);
        return reply(text.toString(), request.level(), last.get());
    }

    /** The time limit for one call is in GeminiConfig. */
    @Override
    public Reply sort(String complaint, Level level) {
        ChatResponse response = sorter.prompt()
                .user(user -> user.text("{complaint}").param("complaint", complaint))
                .options(ChatOptions.builder().model(nameOf(level)))
                .call().chatResponse();
        return reply(textOf(response), level, response);
    }

    /**
     * Spring AI sends the rules, the earlier turns, the question and the tool descriptions.
     * It runs the tool that the model asks for and sends the result back, until the model writes its answer.
     */
    private ChatClient.ChatClientRequestSpec prepare(Request request) {
        List<Message> earlier = new ArrayList<>();
        for (Turn turn : request.history()) {
            earlier.add(new UserMessage(turn.question()));
            earlier.add(new AssistantMessage(turn.answer()));
        }
        return chat.prompt()
                .system(rules -> rules.param("brand", request.brand()).param("person", request.person()))
                .messages(earlier)
                .user(user -> user.text("{question}").param("question", request.question()))
                .options(ChatOptions.builder().model(nameOf(request.level())))
                .tools(request.tools().forModel());
    }

    private Reply reply(String text, Level level, ChatResponse response) {
        if (text.isBlank()) {
            throw new IllegalStateException("The model returned no text");
        }
        Integer tokens = response.getMetadata().getUsage().getTotalTokens();
        return new Reply(text, nameOf(level), tokens == null ? 0 : tokens);
    }

    private String nameOf(Level level) {
        return level == Level.STRONG ? strongModel : lightModel;
    }

    /** Some parts of a stream contain no text, for example a request for a tool. */
    private static String textOf(ChatResponse part) {
        boolean empty = part.getResult() == null || part.getResult().getOutput().getText() == null;
        return empty ? "" : part.getResult().getOutput().getText();
    }
}
