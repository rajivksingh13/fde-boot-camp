package com.pizza.assistant.documents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class FakeEmbeddingsTest {

    private final FakeEmbeddings embeddings = new FakeEmbeddings();

    private double similar(String one, String two) {
        List<float[]> v = embeddings.of(List.of(one, two));
        double product = 0;
        double first = 0;
        double second = 0;
        for (int i = 0; i < Embeddings.SIZE; i++) {
            product += v.get(0)[i] * v.get(1)[i];
            first += v.get(0)[i] * v.get(0)[i];
            second += v.get(1)[i] * v.get(1)[i];
        }
        return product / Math.sqrt(first * second);
    }

    @Test
    void understandsWithoutMeat() {
        String question = "Something without meat, please";

        assertTrue(similar(question, "Margherita pizza: Tomato and mozzarella. Vegetarian and mild.")
                > similar(question, "Chicken Tikka pizza: Spicy chicken. Not vegetarian, contains meat."));
    }

    @Test
    void everyVectorHasTheSizeOfTheColumn() {
        assertEquals(Embeddings.SIZE, embeddings.of(List.of("xyz")).getFirst().length);
    }
}
