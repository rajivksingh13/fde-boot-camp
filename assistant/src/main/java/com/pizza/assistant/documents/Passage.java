package com.pizza.assistant.documents;

/** One section of a document. The model gets a few of these, never the whole document. */
public record Passage(String source, String title, String text) {
}
