package com.pizza.assistant.model;

import java.util.List;
import java.util.function.Consumer;

import com.pizza.assistant.tools.Toolbox;

/** The one place where an AI model is called. The rest of the code doesn't know which model it is. */
public interface AiModel {

    /**
     * @param brand   name of the brand, for the prompt
     * @param person  who is asking: a customer or a store manager
     * @param history earlier turns of this conversation, oldest first
     */
    record Request(String question, String brand, String person, List<Turn> history, Level level, Toolbox tools) {

        public Request with(Level other) {
            return new Request(question, brand, person, history, other, tools);
        }
    }

    /** @param tokens tokens read and written; an estimate for the fake model */
    record Reply(String text, String model, int tokens) {
    }

    /** Waits for the complete answer. */
    Reply answer(Request request);

    /** Hands over each piece of text as soon as the model writes it, and returns the complete answer at the end. */
    Reply stream(Request request, Consumer<String> onText);
}
