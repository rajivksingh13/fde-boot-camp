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

    /** Also common typing mistakes and some Hindi words. One call to the store too many is better than one too few. */
    private static final Pattern ALLERGY = Pattern.compile("al+[ae]rg|el+[ae]rg|intoleran|anaphyla|c(o)?eliac"
            + "|nuts?\\b|nut-free|cashew|almond|pistachio|gluten|\\bwheat|lactose|dairy|\\bmilk\\b|\\begg(s|less)?\\b"
            + "|\\bsoy|sesame|mustard|shellfish|seafood|makes? (me|him|her|them)\\b.{0,15}\\b(sick|ill)\\b"
            + "|moongfali|mungfali|doodh|\u090f\u0932\u0930\u094d\u091c\u0940|\u092e\u0942\u0902\u0917\u092b\u0932\u0940|\u0926\u0942\u0927", Pattern.CASE_INSENSITIVE);

    /** After an allergy was mentioned, "So is the Margherita safe for him?" is dangerous too. */
    private static final Pattern ABOUT_EATING = Pattern.compile(
            "\\b(safe|eat|eats|contains?|ingredients?|suitable|for (him|her|them|me))\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern NOT_ABOUT_FOOD = Pattern.compile(
            "\\b(where is|my order|order #?(ord-)?\\d+|refunds?|money back|deliver\\w*|pay|card|cash|upi|offers?|discounts?"
                    + "|how much|price|costs?|late|status|cancel)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOURS =
            Pattern.compile("opening (hours|times)|\\b(when|what time)\\b.*\\byou\\b.*\\b(open|close)|are you (open|closed)", Pattern.CASE_INSENSITIVE);

    private final String openingHours;

    public FixedAnswers(@Value("${assistant.opening-hours}") String openingHours) {
        this.openingHours = openingHours;
    }

    public static boolean mentionsAllergy(String question) {
        return ALLERGY.matcher(question).find();
    }

    /** @param allergyBefore true if this customer has mentioned an allergy earlier in the conversation */
    public Optional<String> find(String question, boolean allergyBefore) {
        if (mentionsAllergy(question) || allergyBefore && isRisky(question)) {
            return Optional.of("Allergies are too important for an automatic answer. "
                    + "Please call the store, and a person will check the ingredients with you.");
        }
        if (HOURS.matcher(question).find()) {
            return Optional.of("We are open every day from " + openingHours + ".");
        }
        return Optional.empty();
    }

    /** Everything counts as risky, unless it is clearly about something else. */
    private static boolean isRisky(String question) {
        return ABOUT_EATING.matcher(question).find()
                || !NOT_ABOUT_FOOD.matcher(question).find() && !HOURS.matcher(question).find();
    }
}
