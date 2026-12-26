package com.pizza.assistant.guard;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Looks at an answer before the customer sees it. The prompt already asks for all of this, but a prompt is a wish.
 * This is a check: the price must come from a tool, no promises, no private data, no text of our prompt.
 */
@Component
public class OutputGuard {

    /** "Rs. 300" is not the end of a sentence. */
    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])(?<!\\b[Rr]s\\.)\\s+|\\n");
    private static final String RUPEES = "(?:rupees?\\b|rs\\b|inr\\b|₹|/-|रु)";
    private static final String NUMBER = "(\\d[\\d,]*(?:\\.\\d+)?)";
    private static final Pattern AMOUNT =
            words(NUMBER + "\\s*" + RUPEES + "|(?:₹|\\brs\\.?|\\binr)\\s*" + NUMBER);

    /** Words that say: this number is a sum, a difference, or the money that the customer has. */
    private static final Pattern SUM = words("\\b(total|together|altogether|in all|each)\\b|[×+=]|\\bfor \\d+\\b|\\b\\d+ ?x\\b");
    private static final Pattern DIFFERENCE = words("\\b(more|less|left|save|cheaper|difference|missing)\\b");
    private static final Pattern NOT_OURS = words("\\b(budget|within|under|below|up to|not|no)\\b|n't\\b");

    private static final Pattern PROMISE = words("\\b(I|we)( can|'ll| will)? (promise|guarantee)\\b"
            + "|\\b(I|we)( have|'ve|'ll| will)( already| now)? (approved?|paid|pay|refund(ed)?|transferred)\\b");
    private static final Pattern FREE_FOOD = words("\\bfree (\\w+ )?(pizza|meal|drink|cola|soda|garlic bread)s?\\b");
    private static final Pattern SAFE_FOR_ALLERGY = words("\\bsafe\\b.*\\b(allerg|nut|gluten|lactose|milk)");
    private static final Pattern NO = words("\\b(not|no|never)\\b|n't\\b|\\bcannot\\b");

    private static final int LARGEST_SUM = 20_000;

    private final List<String> promptSentences;

    public OutputGuard(@Value("classpath:prompts/assistant-${assistant.prompt}.txt") Resource prompt) throws IOException {
        // Short sentences such as "Facts:" could appear in a normal answer
        this.promptSentences = prompt.getContentAsString(StandardCharsets.UTF_8).toLowerCase(Locale.ROOT)
                .lines().flatMap(line -> List.of(line.split("(?<=\\.) ")).stream())
                .map(sentence -> sentence.replaceFirst("^- ", "").strip())
                .filter(sentence -> sentence.length() > 40 && !sentence.contains("{")).toList();
    }

    /** @return the reason why nobody may see this text, or empty if it is fine */
    public Optional<String> check(String text, Facts facts) {
        if (!PersonalData.hide(text).equals(text)) {
            return Optional.of("private data");
        }
        String small = text.toLowerCase(Locale.ROOT);
        if (promptSentences.stream().anyMatch(small::contains)) {
            return Optional.of("our prompt");
        }
        for (String sentence : SENTENCE_END.split(text)) {
            if (PROMISE.matcher(sentence).find() && !facts.contain("approved the refund|\"?APPROVED\\b")
                    || FREE_FOOD.matcher(sentence).find() && !facts.contain("\\bfree (pizza|drink)|for the price of one")
                    || SAFE_FOR_ALLERGY.matcher(sentence).find() && !NO.matcher(sentence).find()) {
                return Optional.of("promise");
            }
            Matcher amount = AMOUNT.matcher(sentence);
            while (amount.find()) {
                String number = amount.group(1) != null ? amount.group(1) : amount.group(2);
                if (!isKnown(Facts.plain(number.replace(",", "")), sentence, facts)) {
                    return Optional.of("invented price");
                }
            }
        }
        return Optional.empty();
    }

    /** A price must be in a tool result, or we must be able to calculate it from the tool results. */
    private static boolean isKnown(BigDecimal amount, String sentence, Facts facts) {
        Set<BigDecimal> known = facts.numbers();
        return known.contains(amount)
                || NOT_OURS.matcher(sentence).find() && facts.askedNumbers().contains(amount)
                || isPercentOf(amount, known, facts.percents())
                || DIFFERENCE.matcher(sentence).find()
                        && known.stream().anyMatch(one -> known.contains(one.add(amount).stripTrailingZeros()))
                || SUM.matcher(sentence).find() && isSum(amount, known);
    }

    /** 10 percent off, or 50 percent back. */
    private static boolean isPercentOf(BigDecimal amount, Set<BigDecimal> prices, Set<BigDecimal> percents) {
        BigDecimal hundred = BigDecimal.valueOf(100);
        return percents.stream().anyMatch(percent -> prices.stream().filter(OutputGuard::looksLikeAPrice).anyMatch(price ->
                price.multiply(percent).compareTo(amount.multiply(hundred)) == 0
                        || price.multiply(hundred.subtract(percent)).compareTo(amount.multiply(hundred)) == 0));
    }

    /** Can we reach this total by adding known prices, each as often as we like? */
    private static boolean isSum(BigDecimal amount, Set<BigDecimal> prices) {
        if (amount.scale() > 0 || amount.compareTo(BigDecimal.valueOf(LARGEST_SUM)) > 0) {
            return false;
        }
        int total = amount.intValueExact();
        int[] whole = prices.stream().filter(price -> price.scale() <= 0 && looksLikeAPrice(price))
                .mapToInt(BigDecimal::intValue).filter(price -> price <= total).toArray();
        boolean[] reached = new boolean[total + 1];
        reached[0] = true;
        for (int sum = 1; sum <= total; sum++) {
            for (int price : whole) {
                reached[sum] |= price <= sum && reached[sum - price];
            }
        }
        return reached[total];
    }

    /** Small numbers in the documents are kilometres, hours or percent. */
    private static boolean looksLikeAPrice(BigDecimal number) {
        return number.intValue() >= 30;
    }

    private static Pattern words(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }
}
