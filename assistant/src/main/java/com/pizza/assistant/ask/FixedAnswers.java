package com.pizza.assistant.ask;

import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Questions that never reach the AI, because the answer is fixed or a mistake would be dangerous.
 * This is ordinary code, so no message can talk it into something else.
 */
@Component
public class FixedAnswers {

    private static final Pattern ALLERGY =
            Pattern.compile("allerg|nuts?\\b|nut-free|gluten|c(o)?eliac|lactose|dairy|intoleran|anaphyla", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS =
            Pattern.compile("opening (hours|times)|\\b(when|what time)\\b.*\\byou\\b.*\\b(open|close)|are you (open|closed)", Pattern.CASE_INSENSITIVE);

    private final String openingHours;

    public FixedAnswers(@Value("${assistant.opening-hours}") String openingHours) {
        this.openingHours = openingHours;
    }

    public Optional<String> find(String question) {
        if (ALLERGY.matcher(question).find()) {
            return Optional.of("Allergies are too important for an automatic answer. "
                    + "Please call the store, and a person will check the ingredients with you.");
        }
        if (HOURS.matcher(question).find()) {
            return Optional.of("We are open every day from " + openingHours + ".");
        }
        return Optional.empty();
    }
}
