package com.pizza.assistant.ask;

import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import com.pizza.assistant.RequestIdFilter;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.Level;
import com.pizza.assistant.model.ModelRouter;
import com.pizza.assistant.model.Turn;
import com.pizza.assistant.orders.OrderClient;
import com.pizza.assistant.tools.Toolbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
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

    static final String PROMPT_VERSION = "v3";
    static final String FACTS_MISSING =
            "I can't reach our systems at the moment, and I don't want to guess. Please try again in a few minutes.";
    static final String MODEL_DOWN =
            "Our assistant is not available at the moment. You can still order, or call the store.";

    private static final Logger log = LoggerFactory.getLogger(AskService.class);

    private final Brands brands;
    private final FixedAnswers fixed;
    private final AnswerCache cache;
    private final ModelRouter router;
    private final AiModel model;
    private final OrderClient orders;
    private final Documents documents;
    private final Conversations conversations;

    public AskService(Brands brands, FixedAnswers fixed, AnswerCache cache, ModelRouter router, AiModel model,
                      OrderClient orders, Documents documents, Conversations conversations) {
        this.brands = brands;
        this.fixed = fixed;
        this.cache = cache;
        this.router = router;
        this.model = model;
        this.orders = orders;
        this.documents = documents;
        this.conversations = conversations;
    }

    public Answer ask(Ask ask) {
        String brand = brands.of(ask.customer());
        Work work = new Work(brand, ask.onText(), Toolbox.forCustomer(ask.customer(), brand, orders, documents));

        Optional<String> known = fixed.find(ask.question());
        if (known.isPresent()) {
            return work.answer(known.get(), "code");
        }

        String question = PersonalData.hide(ask.question());
        Level level = router.choose(question);
        // A complete, easy question has the same answer for everybody, so it doesn't need the conversation.
        boolean forEverybody = level == Level.LIGHT && AnswerCache.isComplete(question);
        Optional<String> cached = forEverybody && ask.useCache() ? cache.find(brand, question) : Optional.empty();
        if (cached.isPresent()) {
            conversations.remember(ask.customer(), ask.conversationId(), new Turn(question, cached.get()));
            return work.answer(cached.get(), "cache");
        }

        List<Turn> history = forEverybody ? List.of() : conversations.history(ask.customer(), ask.conversationId());
        AiModel.Reply reply;
        try {
            reply = askModel(new AiModel.Request(question, brands.name(brand), history, level, work.tools), work);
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
            cache.remember(brand, question, reply.text());
        }
        conversations.remember(ask.customer(), ask.conversationId(), new Turn(question, reply.text()));
        return work.answer(reply.text(), "model");
    }

    /** If the chosen model fails before it has written anything, the other one tries. */
    private AiModel.Reply askModel(AiModel.Request request, Work work) {
        try {
            return work.call(model, request);
        } catch (UncheckedIOException e) {
            throw e;
        } catch (RuntimeException e) {
            if (work.firstWords > 0) {
                throw e;
            }
            log.warn("The {} model failed, trying the other one: {}", request.level(), String.valueOf(e.getMessage()));
            return work.call(model, request.with(request.level().other()));
        }
    }

    /** What we know about one question while we work on it. */
    private static final class Work {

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

        AiModel.Reply call(AiModel model, AiModel.Request request) {
            AiModel.Reply reply = onText == null ? model.answer(request) : model.stream(request, text -> {
                if (firstWords == 0) {
                    firstWords = Math.max(1, millis());
                }
                onText.accept(text);
            });
            level = request.level();
            modelName = reply.model();
            tokens = reply.tokens();
            return reply;
        }

        Answer answer(String text, String by) {
            long millis = millis();
            // The question is not logged, because it may contain personal data.
            log.info("Answered by {}, brand {}, model {}, {} tokens, {} ms", by, brand, modelName, tokens, millis);
            return new Answer(text, new Answer.Meta(MDC.get(RequestIdFilter.KEY), brand, by,
                    level == null ? "none" : level.name().toLowerCase(Locale.ROOT), modelName, PROMPT_VERSION,
                    tools.log().calls(), tools.log().sources(), tokens, firstWords > 0 ? firstWords : millis, millis));
        }

        private long millis() {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }
}
