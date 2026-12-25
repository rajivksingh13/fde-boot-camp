package com.pizza.assistant.documents;

import java.util.List;

/** Finds the passages that help to answer a question. Later you can replace the search without touching the rest. */
public interface Documents {

    /** Best match first. Only passages of this brand that a customer may read. */
    List<Passage> search(String brand, String question);
}
