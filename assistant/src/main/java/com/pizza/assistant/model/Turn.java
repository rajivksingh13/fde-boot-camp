package com.pizza.assistant.model;

/** One earlier question of the conversation, and its answer. */
public record Turn(String question, String answer) {
}
