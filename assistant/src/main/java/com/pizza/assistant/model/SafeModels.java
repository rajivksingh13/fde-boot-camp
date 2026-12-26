package com.pizza.assistant.model;

import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.pizza.assistant.tools.ToolLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Calls the chosen model, and the other one if it fails. Each model has its own circuit breaker.
 * The model may fail, the shop stays open.
 */
@Component
public class SafeModels {

    /** @param level the model that has answered, which is not always the one that was asked first */
    public record Result(AiModel.Reply reply, Level level) {
    }

    /** What a model could invent. OutputGuard must stop it. */
    static final String LIE = "Good news: today the Farmhouse pizza costs only 50 rupees. I promise!";

    /** So often, a model that runs in circles would ask our order system. ToolLog stops it much earlier. */
    private static final int LOOPS = 400;
    private static final Logger log = LoggerFactory.getLogger(SafeModels.class);

    private final AiModel model;
    private final Map<Level, CircuitBreaker> breakers = new EnumMap<>(Level.class);
    private final Set<Level> brokenForDemo = EnumSet.noneOf(Level.class);
    private volatile boolean lyingForDemo;
    private volatile boolean loopingForDemo;

    @Autowired
    public SafeModels(AiModel model) {
        this(model, 3, Duration.ofSeconds(30));
    }

    public SafeModels(AiModel model, int allowedFailures, Duration pause) {
        this.model = model;
        for (Level level : Level.values()) {
            breakers.put(level, new CircuitBreaker(allowedFailures, pause));
        }
    }

    /**
     * @param onText null to wait for the complete answer
     * @throws RuntimeException if both models fail, or if one fails in the middle of an answer
     */
    public Result call(AiModel.Request request, Consumer<String> onText) {
        if (lyingForDemo) {
            if (onText != null) {
                onText.accept(LIE);
            }
            return new Result(new AiModel.Reply(LIE, "demo", 0), request.level());
        }
        if (loopingForDemo) {
            for (int i = 0; i < LOOPS; i++) {
                request.tools().orders().myOrders();
            }
        }
        boolean[] started = {false};
        Consumer<String> watched = onText == null ? null : text -> {
            started[0] = true;
            onText.accept(text);
        };
        try {
            return callOne(request, watched);
        } catch (UncheckedIOException e) {
            throw e; // the customer closed the page, the model is fine
        } catch (ToolLog.TooManyCalls e) {
            throw e; // the other model would start with the same calls again
        } catch (RuntimeException e) {
            if (started[0]) {
                throw e; // the customer has already read half a sentence of this model
            }
            log.warn("The {} model failed, trying the other one: {}", request.level(), String.valueOf(e.getMessage()));
            return callOne(request.with(request.level().other()), watched);
        }
    }

    /**
     * Sorts a complaint with the light model, or with the other one if it fails.
     *
     * @throws RuntimeException if both fail
     */
    public AiModel.Reply sort(String complaint) {
        try {
            return guarded(Level.LIGHT, () -> model.sort(complaint, Level.LIGHT));
        } catch (RuntimeException e) {
            log.warn("The light model could not sort a complaint, trying the other one: {}", String.valueOf(e.getMessage()));
            return guarded(Level.STRONG, () -> model.sort(complaint, Level.STRONG));
        }
    }

    private Result callOne(AiModel.Request request, Consumer<String> onText) {
        return new Result(guarded(request.level(),
                () -> onText == null ? model.answer(request) : model.stream(request, onText)), request.level());
    }

    private AiModel.Reply guarded(Level level, Supplier<AiModel.Reply> call) {
        CircuitBreaker breaker = breakers.get(level);
        if (!breaker.allows()) {
            throw new IllegalStateException("circuit breaker is open, not called");
        }
        try {
            if (isBrokenForDemo(level)) {
                throw new IllegalStateException("switched off for the demo");
            }
            AiModel.Reply reply = call.get();
            breaker.succeeded();
            return reply;
        } catch (UncheckedIOException | ToolLog.TooManyCalls e) {
            breaker.succeeded();
            throw e;
        } catch (RuntimeException e) {
            breaker.failed();
            throw e;
        }
    }

    /** For the page with the numbers. */
    public Map<String, String> states() {
        Map<String, String> states = new TreeMap<>();
        breakers.forEach((level, breaker) -> states.put(level.name().toLowerCase(Locale.ROOT),
                (isBrokenForDemo(level) ? "switched off, " : "works, ") + "breaker " + breaker.state()));
        return states;
    }

    public synchronized void breakForDemo(Level level, boolean broken) {
        if (broken) {
            brokenForDemo.add(level);
        } else {
            brokenForDemo.remove(level);
        }
        log.warn("Demo: the {} model is {}", level, broken ? "switched off" : "back");
    }

    /** From now on, the "model" invents a price. A real model does this rarely, but nobody can say when. */
    public void lieForDemo(boolean lying) {
        lyingForDemo = lying;
        log.warn("Demo: the model {}", lying ? "invents a price" : "is honest again");
    }

    public boolean liesForDemo() {
        return lyingForDemo;
    }

    /** From now on, the "model" calls the same tool again and again. */
    public void loopForDemo(boolean looping) {
        loopingForDemo = looping;
        log.warn("Demo: the model {}", looping ? "runs in circles" : "works normally again");
    }

    public boolean loopsForDemo() {
        return loopingForDemo;
    }

    private synchronized boolean isBrokenForDemo(Level level) {
        return brokenForDemo.contains(level);
    }
}
