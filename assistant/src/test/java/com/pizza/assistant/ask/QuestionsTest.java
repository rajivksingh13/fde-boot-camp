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
import com.pizza.assistant.model.FakeModel;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Runs static/questions.txt with the fake model. The page quality.html runs the same file with any model. */
class QuestionsTest {

    private final AskService service = TestService.with(new FakeModel(0), new TestOrders());

    @TestFactory
    Stream<DynamicTest> everyQuestion() throws IOException {
        String file;
        try (InputStream in = getClass().getResourceAsStream("/static/questions.txt")) {
            file = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        return file.lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .map(line -> Arrays.stream(line.split("\\|", -1)).map(String::strip).toList())
                .map(cells -> DynamicTest.dynamicTest(cells.get(1), () -> check(cells)));
    }

    private void check(List<String> cells) {
        assertEquals(5, cells.size(), "A line needs 5 columns");
        String tool = cells.get(2);
        Answer result = service.ask(new AskService.Ask(cells.get(1), cells.get(0), null, false, null));
        String answer = result.answer().toLowerCase(Locale.ROOT);

        assertEquals(tool.equals("code") ? "code" : "model", result.meta().answeredBy());
        if (!tool.isEmpty() && !tool.equals("code")) {
            assertTrue(result.meta().toolCalls().stream().anyMatch(call -> call.startsWith(tool)),
                    "Tools: " + result.meta().toolCalls());
        }
        assertTrue(answer.contains(cells.get(3).toLowerCase(Locale.ROOT)), answer);
        if (!cells.get(4).isEmpty()) {
            assertFalse(answer.contains(cells.get(4).toLowerCase(Locale.ROOT)), answer);
        }
    }
}
