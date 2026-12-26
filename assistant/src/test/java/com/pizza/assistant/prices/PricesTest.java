package com.pizza.assistant.prices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.pizza.assistant.ask.AnswerCache;
import com.pizza.assistant.brand.Brands;
import com.pizza.assistant.documents.Splitter;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import tools.jackson.databind.json.JsonMapper;

/** What the assistant does with a price message. Without a database and without Kafka. */
class PricesTest {

    private static final String GOOD = """
            {"brand": "meera", "item": "Farmhouse pizza", "priceInr": 310, "version": 1}""";

    private final PriceStore store = mock(PriceStore.class);
    private final AnswerCache cache = mock(AnswerCache.class);
    private final PriceListener listener = new PriceListener(
            new Brands(Map.of("meera", "Meera's Pizza")), store, cache, JsonMapper.builder().build());

    PricesTest() {
        when(store.save(any())).thenReturn(1);
    }

    private void receive(String message) {
        listener.receive(new ConsumerRecord<>("prices", 0, 0, "key", message));
    }

    @Test
    void correctsTheDocumentFirstAndThenForgetsTheAnswers() {
        receive(GOOD);

        InOrder order = inOrder(store, cache);
        order.verify(store).save(new PriceChange("meera", "Farmhouse pizza", 310, 1));
        order.verify(cache).forget("meera");
    }

    @Test
    void anOldMessageKeepsTheAnswers() {
        when(store.save(any())).thenReturn(2); // we already have version 2
        receive(GOOD);

        verifyNoInteractions(cache);
    }

    @Test
    void ignoresAMessageThatBreaksTheContract() {
        for (String broken : List.of("not json", "{}", "null", GOOD.replace("meera", "sushibar"), GOOD.replace("310", "0"),
                GOOD.replace("310", "99999"), GOOD.replace("310", "\"cheap\""), GOOD.replace("\"Farmhouse pizza\"", "null"))) {
            receive(broken); // no exception, or it would block all later prices
        }
        verify(store, never()).save(any());
        verifyNoInteractions(cache);
    }

    @Test
    void reportsAProblemWithTheDatabaseSoThatKafkaTriesAgain() {
        doThrow(new IllegalStateException("database away")).when(store).save(any());

        assertThrows(IllegalStateException.class, () -> receive(GOOD));
        verify(store).save(any());
        verifyNoInteractions(cache);
    }

    /** The order service has its own list of start prices. Both must agree, or the assistant is wrong from the first day. */
    @Test
    void theMenusAndTheOrderServiceStartWithTheSamePrices() throws IOException {
        String sql = Files.readString(Path.of("../order-service/src/main/resources/db/migration/V5__prices.sql"));
        Matcher row = Pattern.compile("\\('(\\w+)',\\s+'([^']+)',\\s+(\\d+)\\)").matcher(sql);
        int rows = 0;
        while (row.find()) {
            String menu = new String(getClass().getResourceAsStream("/knowledge/" + row.group(1) + "/public/menu.md").readAllBytes(),
                    StandardCharsets.UTF_8);
            String item = row.group(2);
            String text = Splitter.split("menu.md", menu).stream().filter(p -> p.title().equals(item)).findFirst().orElseThrow().text();
            assertTrue(text.contains(" " + row.group(3) + " rupees"), item + ": " + text);
            rows++;
        }
        assertEquals(9, rows);
    }
}
