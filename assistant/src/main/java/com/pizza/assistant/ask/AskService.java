package com.pizza.assistant.ask;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;

import com.pizza.assistant.RequestIdFilter;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.guard.CheckedStream;
import com.pizza.assistant.guard.Facts;
import com.pizza.assistant.guard.InputGuard;
import com.pizza.assistant.guard.OutputGuard;
import com.pizza.assistant.guard.PersonalData;
import com.pizza.assistant.login.Person;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.Level;
import com.pizza.assistant.model.ModelRouter;
import com.pizza.assistant.model.SafeModels;
import com.pizza.assistant.model.Turn;
import com.pizza.assistant.tools.ToolLog;
import com.pizza.assistant.tools.Toolbox;
import com.pizza.assistant.tools.ToolboxFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Decides who answers, the cheapest first: fixed code, guard, cache, light model, strong model. */
@Service
public class AskService {

    /**
     * @param conversationId null if nothing should be remembered
     * @param useCache       false if the answer must be new, for example in a quality check
     * @param onText         gets the text piece by piece, or null to wait for the complete answer
     */
    public record Ask(String question, Person person, String conversationId, boolean useCache,
                      Consumer<String> onText) {
    }

    static final String FACTS_MISSING =
            "I can't reach our systems at the moment, and I don't want to guess. Please try again in a few minutes.";
    static final String MODEL_DOWN =
            "Our assistant is not available at the moment. You can still order, or call the store.";
    static final String ANSWER_STOPPED =
            "I could not check my answer, so I would rather not give it. Please ask in other words, or call the store.";

    static final String TOO_MANY_CALLS =
            "I have searched for long enough and can't answer this. Please ask in other words, or call the store.";

    private static final Logger log = LoggerFactory.getLogger(AskService.class);

    private final Brands brands;
    private final FixedAnswers fixed;
    private final InputGuard inputGuard;
    private final OutputGuard outputGuard;
    private final AnswerCache cache;
    private final ModelRouter router;
    private final SafeModels models;
    private final String version;
    private final String promptVersion;
    private final ToolboxFactory toolboxes;
    private final Conversations conversations;

    public AskService(Brands brands, FixedAnswers fixed, InputGuard inputGuard, OutputGuard outputGuard,
                      AnswerCache cache, ModelRouter router, SafeModels models,
                      ToolboxFactory toolboxes, Conversations conversations,
                      @Value("${assistant.version:1}") String version,
                      @Value("${assistant.prompt}") String promptVersion) {
        this.brands = brands;
        this.fixed = fixed;
        this.inputGuard = inputGuard;
        this.outputGuard = outputGuard;
        this.cache = cache;
        this.router = router;
        this.models = models;
        this.version = version;
        this.promptVersion = promptVersion;
        this.toolboxes = toolboxes;
        this.conversations = conversations;
    }

    public Answer ask(Ask ask) {
        Reader reader = brands.readerOf(ask.person());
        Work work = new Work(reader.brand(), ask.onText(), toolboxes.forPerson(ask.person(), reader));

        String question = PersonalData.hide(ask.question());
        Optional<String> known = fixed.find(question, conversations.allergy(ask.person(), ask.conversationId()));
        if (known.isPresent()) {
            conversations.remember(ask.person(), ask.conversationId(), new Turn(question, known.get()));
            return work.answer(known.get(), "code");
        }

        Optional<InputGuard.Stop> stop = inputGuard.check(question);
        if (stop.isPresent()) {
            // not remembered, so the trick can't work in the next question either
            return work.stopped(stop.get().reason(), stop.get().answer());
        }

        Level level = router.choose(question);
        // A complete, easy question has the same answer for everybody, so it doesn't need the conversation.
        boolean forEverybody = level == Level.LIGHT && AnswerCache.isComplete(question);
        Optional<String> cached = forEverybody && ask.useCache() && !models.liesForDemo() && !models.loopsForDemo() ? cache.find(reader, question) : Optional.empty();
        if (cached.isPresent()) {
            conversations.remember(ask.person(), ask.conversationId(), new Turn(question, cached.get()));
            return work.answer(cached.get(), "cache");
        }

        List<Turn> history = forEverybody ? List.of() : conversations.history(ask.person(), ask.conversationId());
        long changes = cache.changes();
        AiModel.Reply reply;
        Optional<String> problem;
        try {
            CheckedStream checked = new CheckedStream(
                    text -> outputGuard.check(text, factsOf(work.tools, history, question)), work::show);
            reply = work.call(models, checked, new AiModel.Request(question, brands.name(reader.brand()),
                    reader.staff() ? "a store manager" : "a customer", history, level, work.tools));
            problem = checked.finish();
        } catch (UncheckedIOException e) {
            throw e; // the customer closed the page
        } catch (ToolLog.TooManyCalls e) {
            return work.stopped("too many tool calls", TOO_MANY_CALLS);
        } catch (RuntimeException e) {
            log.error("Both models failed", e);
            return work.answer(MODEL_DOWN, "fallback");
        }
        if (work.tools.log().unavailable()) {
            // The facts are missing, so we don't trust the sentence, however good it sounds.
            return work.answer(FACTS_MISSING, "fallback");
        }
        if (problem.isPresent()) {
            return work.stopped(problem.get(), ANSWER_STOPPED);
        }

        if (forEverybody && work.tools.log().onlyDocuments()) {
            cache.remember(reader, question, reply.text(), changes);
        }
        conversations.remember(ask.person(), ask.conversationId(), new Turn(question, reply.text()));
        return work.answer(reply.text(), "model");
    }

    /** What the AI may talk about: results of its tools, and earlier answers, because they were checked too. */
    private static Facts factsOf(Toolbox tools, List<Turn> history, String question) {
        List<String> known = new ArrayList<>(tools.log().facts());
        List<String> asked = new ArrayList<>(List.of(question));
        for (Turn turn : history) {
            known.add(turn.answer());
            asked.add(turn.question());
        }
        return new Facts(known, asked);
    }

    /** What we know about one question while we work on it. */
    private final class Work {

        private final long start = System.nanoTime();
        private final String brand;
        private final Consumer<String> onText;
        private final Toolbox tools;
        private String guard = "none";
        private Level level;
        private String modelName = "none";
        private int tokens;
        private volatile long firstWords;

        Work(String brand, Consumer<String> onText, Toolbox tools) {
            this.brand = brand;
            this.onText = onText;
            this.tools = tools;
        }

        AiModel.Reply call(SafeModels models, CheckedStream checked, AiModel.Request request) {
            SafeModels.Result result = models.call(request, onText == null ? null : checked);
            if (onText == null) {
                checked.accept(result.reply().text());
            }
            level = result.level();
            modelName = result.reply().model();
            tokens = result.reply().tokens();
            return result.reply();
        }

        /** Shows a checked piece of the answer to the customer. */
        void show(String text) {
            if (firstWords == 0) {
                firstWords = Math.max(1, millis());
            }
            if (onText != null) {
                onText.accept(text);
            }
        }

        Answer stopped(String reason, String text) {
            guard = reason;
            return answer(text, "guard");
        }

        Answer answer(String text, String by) {
            long millis = millis();
            // One line with everything we need to explain this answer later. In the JSON log, each value is a field.
            // The question itself is not logged, because it may contain personal data.
            log.atInfo().addKeyValue("answeredBy", by).addKeyValue("guard", guard).addKeyValue("brand", brand).addKeyValue("model", modelName)
                    .addKeyValue("prompt", promptVersion).addKeyValue("version", version)
                    .addKeyValue("tools", String.join(", ", tools.log().calls()))
                    .addKeyValue("documents", String.join(", ", tools.log().sources()))
                    .addKeyValue("tokens", tokens).addKeyValue("millis", millis)
                    .log("Answered by {}, model {}, {} tokens, {} ms", by, modelName, tokens, millis);
            return new Answer(text, new Answer.Meta(MDC.get(RequestIdFilter.KEY), version, brand, by, guard,
                    level == null ? "none" : level.name().toLowerCase(Locale.ROOT), modelName, promptVersion,
                    tools.log().calls(), tools.log().sources(), tokens, firstWords > 0 ? firstWords : millis, millis));
        }

        private long millis() {
            return (System.nanoTime() - start) / 1_000_000;
        }
    }
}
