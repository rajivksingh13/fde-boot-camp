package com.pizza.assistant.documents;

import java.util.List;

/** Turns texts into numbers that stand for their meaning. */
public interface Embeddings {

    int SIZE = 768;

    /** Vectors of different models can't be compared, so the name is stored with each vector. */
    String model();

    /** One vector of {@link #SIZE} numbers for each text, in the same order. */
    List<float[]> of(List<String> texts);
}
