package com.pizza.assistant.documents;

import java.util.List;

/** Finds the passages that help to answer a question. There are two ways to search: by words and by meaning. */
public interface Documents {

    /** Best match first. Only passages that this person may read. */
    List<Passage> search(Reader reader, String question);

    /** Call it after the text of a passage has changed. */
    default void refresh() {
    }
}
