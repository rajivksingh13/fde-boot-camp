package com.pizza.assistant.ask;

import java.util.List;

/** The answer, and how it was made. The second part lets you explain the answer weeks later. */
public record Answer(String answer, Meta meta) {

    /**
     * @param version    version of the assistant; during a canary release, two versions run at once
     * @param answeredBy "code", "guard", "cache", "model" or "fallback"
     * @param level      "light" or "strong", or "none" if no model was called
     * @param firstWordsMillis how long the customer waited until text appeared
     * @param sources    the documents that were used, so that a person can check the answer
     * @param guard      why a guard has stopped the question or the answer, or "none"
     * @param model      name of the model, or "none" if no model was called
     */
    public record Meta(String requestId, String version, String brand, String answeredBy, String guard, String level,
                       String model, String promptVersion, List<String> toolCalls, List<String> sources, int tokens,
                       long firstWordsMillis, long millis) {
    }
}
