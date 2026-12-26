package com.pizza.assistant.documents;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Stands in for a real embedding model. Each of the first numbers stands for one topic, and it is 1 if the text is
 * about this topic. A real model works in the same way, but it has learned hundreds of topics by itself.
 */
@Component
@Profile("!gemini & search-meaning")
public class FakeEmbeddings implements Embeddings {

    private static final int FIRST_WORD = 100;
    private static final Map<String, String> TOPICS = new LinkedHashMap<>();

    static {
        TOPICS.put("no meat", "without (any )?meat|no meat|meatless|(?<!not )(?<!non-)vegetarian|veggie|(?<!and )vegan|animal products");
        TOPICS.put("meat", "(?<!without )(?<!without any )(?<!no )meat|chicken|not vegetarian|non-vegetarian");
        TOPICS.put("vegan", "vegan|animal products|without cheese|no cheese|dairy-free");
        TOPICS.put("spicy", "spicy|hot|chilli|fiery|burn\\w*");
        TOPICS.put("pizza", "pizzas?|eat|hungry");
        TOPICS.put("drink", "drinks?|cola|soda|coffee|thirsty");
        TOPICS.put("bring", "deliver\\w*|bring|kilomet\\w*|km|far");
        TOPICS.put("cost of delivery", "delivery costs?|costs? \\w+ delivery|shipping|bring .*(cost|price|charge)");
        TOPICS.put("pay", "pay\\w*|card|cash|upi|wallet");
        TOPICS.put("money back", "refunds?|money back|compensation");
        TOPICS.put("rules", "rules?|policy|percent|what .* get");
        TOPICS.put("late", "late|delay\\w*|slow|waiting");
        TOPICS.put("offer", "offers?|discounts?|deals?|cheaper|two .* for .* one");
        TOPICS.put("staff", "managers?|staff|voucher|bonus|drivers?");
        TOPICS.put("cancel", "cancel\\w*|changed my mind");
        TOPICS.put("broken", "wrong|damaged|broken|cold");
    }

    private static final List<Pattern> PATTERNS = TOPICS.values().stream()
            .map(words -> Pattern.compile("\\b(?:" + words + ")\\b", Pattern.CASE_INSENSITIVE)).toList();

    @Override
    public String model() {
        return "fake";
    }

    @Override
    public List<float[]> of(List<String> texts) {
        return texts.stream().map(FakeEmbeddings::embed).toList();
    }

    private static float[] embed(String text) {
        float[] vector = new float[SIZE];
        for (int i = 0; i < PATTERNS.size(); i++) {
            vector[i] = PATTERNS.get(i).matcher(text).find() ? 1 : 0;
        }
        for (String word : text.toLowerCase(Locale.ROOT).split("\\W+")) {
            if (word.length() > 4) {
                vector[FIRST_WORD + Math.floorMod(word.hashCode(), SIZE - FIRST_WORD - 1)] = 0.4f; // names, such as Farmhouse
            }
        }
        vector[SIZE - 1] = 0.01f; // pgvector can't compare a vector of zeros
        return vector;
    }
}
