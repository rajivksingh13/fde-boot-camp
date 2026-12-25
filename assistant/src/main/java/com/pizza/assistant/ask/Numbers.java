package com.pizza.assistant.ask;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

/** Counts what happens, so that you can compare it with the targets of the client. Since the last start only. */
@Component
public class Numbers {

    private static final int KEEP = 1000;

    /** @param slowFirstWordsMillis 95 of 100 AI answers started faster than this */
    public record Report(int questions, Map<String, Integer> answeredBy, long tokens, long slowFirstWordsMillis) {
    }

    private final Map<String, Integer> answeredBy = new TreeMap<>();
    private final Deque<Long> firstWords = new ArrayDeque<>();
    private int questions;
    private long tokens;

    public synchronized void count(Answer.Meta answer) {
        questions++;
        tokens += answer.tokens();
        boolean model = answer.answeredBy().equals("model");
        answeredBy.merge(model ? answer.level() + " model" : answer.answeredBy(), 1, Integer::sum);
        if (model) {
            firstWords.addLast(answer.firstWordsMillis());
            if (firstWords.size() > KEEP) {
                firstWords.removeFirst();
            }
        }
    }

    public synchronized Report report() {
        long[] sorted = firstWords.stream().mapToLong(Long::longValue).sorted().toArray();
        long slow = sorted.length == 0 ? 0 : sorted[(int) Math.ceil(sorted.length * 0.95) - 1];
        return new Report(questions, new TreeMap<>(answeredBy), tokens, slow);
    }
}
