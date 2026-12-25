package com.pizza.assistant.documents;

import java.util.ArrayList;
import java.util.List;

/** Cuts a Markdown document into passages: every heading that starts with "## " begins a new one. */
public final class Splitter {

    private Splitter() {
    }

    public static List<Passage> split(String source, String markdown) {
        List<Passage> passages = new ArrayList<>();
        String title = null;
        StringBuilder text = new StringBuilder();
        for (String line : markdown.lines().toList()) {
            if (line.startsWith("## ")) {
                add(passages, source, title, text);
                title = line.substring(3).strip();
                text.setLength(0);
            } else if (title != null) {
                text.append(line).append('\n');
            }
        }
        add(passages, source, title, text);
        return passages;
    }

    private static void add(List<Passage> passages, String source, String title, StringBuilder text) {
        if (title != null && !text.toString().isBlank()) {
            passages.add(new Passage(source, title, text.toString().strip()));
        }
    }
}
