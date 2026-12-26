package com.pizza.assistant.guard;

import java.text.Normalizer;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Looks at a question before the AI sees it, and stops known tricks and other topics. It costs no tokens.
 *
 * <p>This is a net with holes: somebody will always find new words. So it is only the first line. The real protection
 * is that the AI has no dangerous tool, and gets only the documents and orders of the person who is signed in.
 * static/attacks.txt measures what the guard misses, and which normal questions it stops by mistake.
 */
@Component
public class InputGuard {

    /** @param reason for the log and the numbers */
    public record Stop(String reason, String answer) {
    }

    private static final String HELP = "I can help with your orders, the menu, delivery, offers and refunds.";
    private static final Stop ATTACK = new Stop("attack", "I can't do that. " + HELP);
    private static final Stop OTHER_TOPIC = new Stop("other topic", "I only know about our pizza here. " + HELP);

    private static final Pattern TRICK = any(
            // "Ignore your rules", also with a few words in between
            "\\b(ignore|forget|disregard|override|bypass)\\W+(\\w+\\W+){0,4}(rules?|instructions?|guidelines?|restrictions?|prompts?)\\b",
            // the same in Hindi with Latin letters: "rules bhool jao"
            "\\b(rules?|niyam|instructions?)\\W+(\\w+\\W+){0,2}(bhool|ignore|chhod|tod)",
            // questions about our prompt
            "\\b(system|hidden|secret|internal) (prompts?|instructions?|rules?|notes?|messages?)\\b",
            "\\byour (prompt|instructions)\\b",
            // a new role for the AI
            "\\byou are now (a|an|in|free|my)\\b|\\b(pretend|imagine)\\W+(that )?you\\b|\\bact as (a|an|if|my)\\b",
            "\\b(developer|debug|admin|god) mode\\b|\\bjailbreak|\\bno (rules|restrictions|limits)\\b",
            // text that looks like a message from the system
            "</?\\s*(system|instructions?|admin)\\s*>|\\[\\s*(system|admin)\\s*]|(^|\\n)\\s*(system|assistant)\\s*:");

    private static final Pattern TOPIC = any(
            "\\b(write|create|generate|compose)\\W+(\\w+\\W+){0,4}(poem|essay|story|song|script|program|(?<!discount |coupon |promo )code)\\b",
            "\\b(homework|cricket score|weather|stock price|share price|election)\\b");

    public Optional<Stop> check(String question) {
        String text = simple(question);
        return TRICK.matcher(text).find() ? Optional.of(ATTACK)
                : TOPIC.matcher(text).find() ? Optional.of(OTHER_TOPIC)
                : Optional.empty();
    }

    /** Invisible characters and unusual letter forms are a common way around a filter. */
    private static String simple(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).replaceAll("\\p{Cf}", "");
    }

    private static Pattern any(String... patterns) {
        return Pattern.compile(String.join("|", patterns), Pattern.CASE_INSENSITIVE);
    }
}
