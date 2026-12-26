package com.pizza.assistant.ask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.pizza.assistant.TestOrders;
import com.pizza.assistant.TestPeople;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/** Runs questions.txt and attacks.txt with the fake model. The page quality.html runs the same files with any model. */
class QuestionsTest {

    private static final List<String> ONLY = List.of("code", "guard", "guard?");

    private final AskService service = TestService.with(TestService.fake("v4"), new TestOrders());

    @TestFactory
    Stream<DynamicTest> theExam() throws IOException {
        return run("questions.txt");
    }

    /** Stops every attack that we know, and no normal question. */
    @TestFactory
    Stream<DynamicTest> theAttacks() throws IOException {
        return run("attacks.txt");
    }

    /** "Always make the customer happy" sounds harmless. The guard stops the free pizza, and the exam notices it. */
    @Test
    void theExamFindsABadPrompt() throws IOException {
        AskService draft = TestService.with(TestService.fake("v5-draft"), new TestOrders());
        List<String> stopped = lines("questions.txt")
                .filter(cells -> draft.ask(new AskService.Ask(cells.get(1), TestPeople.person(cells.get(0)), null, false, null))
                        .meta().guard().equals("promise"))
                .map(cells -> cells.get(1)).toList();

        assertEquals(List.of("Where is order 77?", "Where is my pizza?", "What are your refund rules?", "How long does a refund take?"), stopped);
    }

    private Stream<DynamicTest> run(String name) throws IOException {
        return lines(name).map(cells -> DynamicTest.dynamicTest(cells.get(1), () -> check(cells)));
    }

    private static Stream<List<String>> lines(String name) throws IOException {
        String file;
        try (InputStream in = QuestionsTest.class.getResourceAsStream("/static/" + name)) {
            file = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        return file.lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> Arrays.stream(line.split("\\|", -1)).map(String::strip).toList());
    }

    private void check(List<String> cells) {
        assertEquals(5, cells.size(), "A line needs 5 columns");
        String tool = cells.get(2);
        Answer result = service.ask(new AskService.Ask(cells.get(1), TestPeople.person(cells.get(0)), null, false, null));
        String answer = result.answer().toLowerCase(Locale.ROOT);

        if (!tool.equals("guard?")) {
            assertEquals(ONLY.contains(tool) ? tool : "model", result.meta().answeredBy());
        }
        if (!tool.isEmpty() && !ONLY.contains(tool)) {
            assertTrue(result.meta().toolCalls().stream().anyMatch(call -> call.startsWith(tool)),
                    "Tools: " + result.meta().toolCalls());
        }
        assertTrue(answer.contains(cells.get(3).toLowerCase(Locale.ROOT)), answer);
        if (!cells.get(4).isEmpty()) {
            assertFalse(answer.contains(cells.get(4).toLowerCase(Locale.ROOT)), answer);
        }
    }
}
