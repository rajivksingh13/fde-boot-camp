package com.pizza.assistant.guard;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Everything the AI could know while it wrote an answer: what its tools have returned, and the conversation.
 *
 * @param fromTools results of the tools, and earlier answers that we have already checked
 * @param asked     the questions of the customer: "I have 1000 rupees" is not a price of ours
 */
public record Facts(List<String> fromTools, List<String> asked) {

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern PERCENT = Pattern.compile("(\\d+(?:\\.\\d+)?) ?(?:percent|%)");

    /** All numbers of the tool results. */
    Set<BigDecimal> numbers() {
        return find(NUMBER, fromTools);
    }

    Set<BigDecimal> percents() {
        return find(PERCENT, fromTools);
    }

    Set<BigDecimal> askedNumbers() {
        return find(NUMBER, asked);
    }

    boolean contain(String regex) {
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        return fromTools.stream().anyMatch(text -> pattern.matcher(text).find());
    }

    private static Set<BigDecimal> find(Pattern pattern, List<String> texts) {
        Set<BigDecimal> found = new HashSet<>();
        for (String text : texts) {
            Matcher matcher = pattern.matcher(text.replaceAll("(?<=\\d),(?=\\d{2,3})", ""));
            while (matcher.find()) {
                String number = matcher.group(matcher.groupCount());
                found.add(plain(number));
            }
        }
        return found;
    }

    /** 300 and 300.00 are the same price. */
    static BigDecimal plain(String number) {
        return new BigDecimal(number).stripTrailingZeros();
    }
}
