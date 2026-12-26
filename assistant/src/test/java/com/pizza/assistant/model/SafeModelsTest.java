package com.pizza.assistant.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class SafeModelsTest {

    /** Writes down each call. The light model fails as long as "broken" is true. */
    private static class Unreliable implements AiModel {

        final List<Level> calls = new ArrayList<>();
        boolean broken = true;

        @Override
        public Reply answer(Request request) {
            calls.add(request.level());
            if (broken && request.level() == Level.LIGHT) {
                throw new IllegalStateException("503");
            }
            return new Reply("ok", "test", 1);
        }

        @Override
        public Reply sort(String complaint, Level level) {
            return answer(new Request(complaint, "", "", List.of(), level, null));
        }

        @Override
        public Reply stream(Request request, Consumer<String> onText) {
            onText.accept("Your pizza ");
            return answer(request);
        }
    }

    private final Unreliable model = new Unreliable();
    private final AiModel.Request easy = new AiModel.Request("Hi", "brand", "a customer", List.of(), Level.LIGHT, null);

    @Test
    void theOtherModelAnswers() {
        assertEquals(Level.STRONG, new SafeModels(model, 3, Duration.ofMinutes(1)).call(easy, null).level());
    }

    @Test
    void afterThreeFailuresTheBrokenModelIsNotCalledAnyMore() {
        SafeModels models = new SafeModels(model, 3, Duration.ofMinutes(1));
        for (int i = 0; i < 5; i++) {
            models.call(easy, null);
        }

        assertEquals(3, model.calls.stream().filter(Level.LIGHT::equals).count());
        assertEquals(5, model.calls.stream().filter(Level.STRONG::equals).count());
        assertEquals("works, breaker OPEN", models.states().get("light"));
    }

    @Test
    void afterThePauseItTriesAgain() {
        SafeModels models = new SafeModels(model, 1, Duration.ZERO);
        models.call(easy, null);
        model.broken = false;

        assertEquals(Level.LIGHT, models.call(easy, null).level());
        assertEquals("works, breaker CLOSED", models.states().get("light"));
    }

    @Test
    void neverMixesTwoAnswers() {
        SafeModels models = new SafeModels(model, 3, Duration.ofMinutes(1));

        assertThrows(IllegalStateException.class, () -> models.call(easy, text -> { }));
        assertEquals(List.of(Level.LIGHT), model.calls);
    }

    @Test
    void aClosedPageIsNotAFailureOfTheModel() {
        SafeModels models = new SafeModels(model, 1, Duration.ofMinutes(1));

        assertThrows(UncheckedIOException.class, () -> models.call(easy, text -> {
            throw new UncheckedIOException(new IOException("page closed"));
        }));
        assertEquals("works, breaker CLOSED", models.states().get("light"));
    }

    @Test
    void theOtherModelSortsAComplaintToo() {
        assertEquals("ok", new SafeModels(model, 3, Duration.ofMinutes(1)).sort("cold pizza").text());
        assertEquals(List.of(Level.LIGHT, Level.STRONG), model.calls);
    }

    @Test
    void theDemoSwitchBreaksOneModel() {
        model.broken = false;
        SafeModels models = new SafeModels(model, 3, Duration.ofMinutes(1));
        models.breakForDemo(Level.LIGHT, true);

        assertEquals(Level.STRONG, models.call(easy, null).level());
    }
}
