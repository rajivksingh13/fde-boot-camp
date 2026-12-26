package com.pizza.assistant.guard;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Holds the text of the model back until a sentence is complete, checks it, and only then shows it.
 * That is the price of a check on a stream: the customer waits for the first sentence, not for the first word.
 */
public class CheckedStream implements Consumer<String> {

    private static final Pattern LAST_SENTENCE_END = Pattern.compile("^.*(?:[.!?]\\s|\\n)", Pattern.DOTALL);

    private final Function<String, Optional<String>> check;
    private final Consumer<String> show;
    private final StringBuilder text = new StringBuilder();
    private int shown;
    private String problem;

    /**
     * @param check gets everything written so far, and returns a reason to stop
     * @param show  shows a checked piece to the customer
     */
    public CheckedStream(Function<String, Optional<String>> check, Consumer<String> show) {
        this.check = check;
        this.show = show;
    }

    @Override
    public void accept(String piece) {
        text.append(piece);
        Matcher end = LAST_SENTENCE_END.matcher(text);
        if (problem == null && end.find() && end.end() > shown) {
            release(end.end());
        }
    }

    /** Call it after the last piece. Returns a reason if the answer must not be used. */
    public Optional<String> finish() {
        if (problem == null) {
            release(text.length());
        }
        return Optional.ofNullable(problem);
    }

    private void release(int end) {
        problem = check.apply(text.substring(0, end)).orElse(null);
        if (problem == null) {
            for (String word : text.substring(shown, end).split("(?<=\\s)")) {
                if (!word.isEmpty()) {
                    show.accept(word);
                }
            }
            shown = end;
        }
    }
}
