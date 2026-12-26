package com.pizza.assistant.ask;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import com.pizza.assistant.RequestIdFilter;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.Level;
import com.pizza.assistant.model.ModelRouter;
import com.pizza.assistant.model.SafeModels;
import com.pizza.assistant.model.Turn;
import com.pizza.assistant.tools.Toolbox;
import com.pizza.assistant.tools.ToolboxFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Decides who answers, the cheapest first: fixed code, cache, light model, strong model. */
@Service
public class AskService {

    /**
     * @param conversationId null if nothing should be remembered
     * @param useCache       false if the answer must be new, for example in a quality check
     * @param onText         gets the text piece by piece, or null to wait for the complete answer
     */
    public record Ask(String question, String customer, String conversationId, boolean useCache,
                      Consumer<String> onText) {
    }

    static final String PROMPT_VERSION = "v4";
    static final String FACTS_MISSING =
            "I can't reach our systems at the moment, and I don't want to guess. Please try again in a few minutes.";
    static final String MODEL_DOWN =
            "Our assistant is not available at the moment. You can still order, or call the store.";

    private static final Logger log = LoggerFactory.getLogger(AskService.class);

    private final Brands brands;
    private final FixedAnswers fixed;
    private final AnswerCache cache;
    private final ModelRouter router;
    private final SafeModels models;
    private final String version;
    private final ToolboxFactory toolboxes;
    private final Conversations conversations;

    public AskService(Brands brands, FixedAnswers fixed, AnswerCache cache, ModelRouter router, SafeModels models,
                      ToolboxFactory toolboxes, Conversations conversations,
                      @Value("${assistant.version:1}") String version) {
        this.brands = brands;
        this.fixed = fixed;
        this.cache = cache;
        this.router = router;
        this.models = models;
        this.version = version;
        this.toolboxes = toolboxes;
        this.conversations = conversations;
    }

    public Answer ask(Ask ask) {
        Reader reader = brands.readerOf(ask.customer());
        Work work = new Work(reader.brand(), ask.onText(), toolboxes.forPerson(ask.customer(), reader));

        String question = PersonalData.hide(ask.question());
        Optional<String> known = fixed.find(question, conversations.allergy(ask.customer(), ask.conversationId()));
        if (known.isPresent()) {
            conversations.remember(ask.customer(), ask.conversationId(), new Turn(question, known.get()));
            return work.answer(known.get(), "code");
        }

        Level level = router.choose(question);
        // A complete, easy question has the same answer for everybody, so it doesn't need the conversation.
        boolean forEverybody = level == Level.LIGHT && AnswerCache.isComplete(question);
        Optional<String> cached = forEverybody && ask.useCache() ? cache.find(reader, question) : Optional.empty();
        if (cached.isPresent()) {
            conversations.remember(ask.customer(), ask.conversationId(), new Turn(question, cached.get()));
            return work.answer(cached.get(), "cache");
        }

        List<Turn> history = forEverybody ? List.of() : conversations.history(ask.customer(), ask.conversationId());
        AiModel.Reply reply;
        try {
            reply = work.call(models, new AiModel.Request(question, brands.name(reader.brand()),
                    reader.staff() ? "a store manager" : "a customer", history, level, work.tools));
        } catch (UncheckedIOException e) {
            throw e; // the customer closed the page
        } catch (RuntimeException e) {
            log.error("Both models failed", e);
            return work.answer(MODEL_DOWN, "fallback");
        }
        if (work.tools.log().unavailable()) {
            // The facts are missing, so we don't trust the sentence, however good it sounds.
            return work.answer(FACTS_MISSING, "fallback");
        }

        if (forEverybody && work.tools.log().onlyDocuments()) {
            cache.remember(reader, question, reply.text());
        }
        conversations.remember(ask.customer(), ask.conversationId(), new Turn(question, reply.text()));
        return work.answer(reply.text(), "model");
    }

    /** What we know about one question while we work on it. */
    private final class Work {

        private final long start = System.nanoTime();
        private final String brand;
        private final Consumer<String> onText;
        private final Toolbox tools;
        private Level level;
        private String modelName = "none";
        private int tokens;
        private volatile long firstWords;

        Work(String brand, Consumer<String> onText, Toolbox tools) {
            this.brand = brand;
            this.onText = onText;
            this.tools = tools;
        }

        AiModel.Reply call(SafeModels models, AiModel.Request request) {
            SafeModels.Result result = models.call(request, onText == null ? null : text -> {
                if (firstWords == 0) {
                    firstWords = Math.max(1, millis());
                }
                onText.accept(text);
            });
            level = result.level();
            modelName = result.reply().model();
            tokens = result.reply().tokens();
            return result.reply();
        }

        Answer answer(String text, String by) {
            long millis = millis();
            // One line with everything we need to explain this answer later. In the JSON log, each value is a field.
            // The question itself is not logged, because it may contain personal data.
            log.atInfo().addKeyValue("answeredBy", by).addKeyValue("brand", brand).addKeyValue("model", modelName)
                    .addKeyValue("prompt", PROMPT_VERSION).addKeyValue("version", version)
                    .addKeyValue("tools", String.join(", ", tools.log().calls()))
                    .addKeyValue("documents", String.join(", ", tools.log().sources()))
                    .addKeyValue("tokens", tokens).addKeyValue("millis", millis)
                    .log("Answered by {}, model {}, {} tokens, {} ms", by, modelName, tokens, millis);
            return new Answer(text, new Answer.Meta(MDC.get(RequestIdFilter.KEY), version, brand, by,
                    level == null ? "none" : level.name().toLowerCase(Locale.ROOT), modelName, PROMPT_VERSION,
                    tools.log().calls(), tools.log().sources(), tokens, firstWords > 0 ? firstWords : millis, millis));
        }

        private long millis() {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }
}
