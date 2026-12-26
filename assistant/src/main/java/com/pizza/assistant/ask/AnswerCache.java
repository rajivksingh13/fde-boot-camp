package com.pizza.assistant.ask;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import com.pizza.assistant.documents.Reader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Remembers answers about menu, delivery and rules, so the same question costs tokens only once.
 * It works for all customers of a brand, so three rules keep private data out:
 * the answer used only documents, the model didn't see the conversation, and the brand and the role are part of the key.
 * In memory only: it is empty after a restart. With several instances you would use Redis.
 */
@Component
public class AnswerCache {

    /** @param answer the text to show again */
    private record Entry(String answer, long expiresAt) {
    }

    private static final int MAX_ENTRIES = 500;

    private static final int WORDS = 5;
    private static final Pattern STARTS_LIKE_A_QUESTION =
            Pattern.compile("^(is|are|do|does|can|what|when|which|how|where)\\b");

    /** "How much is it?" and "Is the pizza spicy?" mean something else in every conversation. */
    private static final Pattern NEEDS_THE_CONVERSATION = Pattern.compile(
            "\\b(it|its|that|this|these|those|they|them|one|ones|also|same|other|another|else|instead|then|more|cheaper"
                    + "|my|me|mine|order|orders|(what|how) about|the (pizza|price|total|first|second|last))\\b");

    private final long lifeNanos;
    private long changes;
    private final Map<String, Entry> entries = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Entry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    @Autowired
    public AnswerCache(@Value("${assistant.cache-minutes}") int minutes) {
        this(Duration.ofMinutes(minutes));
    }

    AnswerCache(Duration life) {
        this.lifeNanos = life.toNanos();
    }

    public synchronized Optional<String> find(Reader reader, String question) {
        Entry entry = entries.get(key(reader, question));
        return entry == null || entry.expiresAt() - System.nanoTime() <= 0
                ? Optional.empty() : Optional.of(entry.answer());
    }

    /** How often documents have changed. Read it before you search, and give it to {@link #remember}. */
    public synchronized long changes() {
        return changes;
    }

    /**
     * Call it only for a complete question, answered from documents, without the conversation.
     *
     * @param changesBefore if a document has changed since then, the answer may be old already, and we don't keep it
     */
    public synchronized void remember(Reader reader, String question, String answer, long changesBefore) {
        if (changesBefore != changes) {
            return;
        }
        entries.put(key(reader, question), new Entry(answer, System.nanoTime() + lifeNanos));
    }

    /** A document of this brand has changed. */
    public synchronized void forget(String brand) {
        changes++;
        entries.keySet().removeIf(key -> key.startsWith(brand + "/"));
    }

    /**
     * True for "Is there an offer on Tuesday?": everybody means the same, in every conversation.
     * The rule is strict on purpose. If it says no, we only pay a few tokens more.
     */
    public static boolean isComplete(String question) {
        String text = simple(question);
        return text.split(" ").length >= WORDS && STARTS_LIKE_A_QUESTION.matcher(text).find()
                && !NEEDS_THE_CONVERSATION.matcher(text).find();
    }

    private static String key(Reader reader, String question) {
        return reader.brand() + (reader.staff() ? "/staff/" : "/") + simple(question);
    }

    /** "Is the Paneer Tikka spicy?" and "is the paneer tikka  spicy" are the same question. */
    private static String simple(String question) {
        return question.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").strip();
    }
}
