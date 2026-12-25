package com.pizza.assistant.model;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Sends easy questions to the light model and hard ones to the strong model. Plain rules cost nothing and
 * are easy to explain. If they are not good enough later, a small model can decide instead.
 */
@Component
public class ModelRouter {

    private static final int LONG_QUESTION = 160;

    /** Money, complaints, and questions that need several steps or some maths. */
    private static final Pattern HARD = Pattern.compile(
            "\\b(refund|money back|complain\\w*|angry|terrible|plan|recommend|suggest|compare|cheapest|budget|together"
                    + "|total|for \\d+ (people|persons|guests|friends|adults|kids))\\b", Pattern.CASE_INSENSITIVE);

    public Level choose(String question) {
        boolean severalQuestions = question.indexOf('?') != question.lastIndexOf('?');
        return question.length() > LONG_QUESTION || severalQuestions || HARD.matcher(question).find()
                ? Level.STRONG : Level.LIGHT;
    }
}
