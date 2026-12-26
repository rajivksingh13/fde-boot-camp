package com.pizza.assistant;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.documents.Passage;
import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.documents.Splitter;

/** The real documents of both brands, with a very simple search. So the tests need no database. */
public class TestDocuments implements Documents {

    private static final Set<String> COMMON = Set.of("a", "the", "is", "are", "for", "to", "do", "does", "you", "your",
            "i", "my", "me", "what", "how", "on", "by", "can", "there", "and", "of", "in", "it", "an");

    private final Map<String, List<Passage>> passages = Map.of(
            "meera", load("meera/public", "menu.md", "delivery.md", "refunds.md", "offers.md"),
            "nightowl", load("nightowl/public", "menu.md", "delivery.md", "refunds.md"));

    private static List<Passage> load(String folder, String... files) {
        return Arrays.stream(files)
                .flatMap(file -> Splitter.split(file, read("/knowledge/" + folder + "/" + file)).stream())
                .toList();
    }

    @Override
    public List<Passage> search(Reader reader, String question) {
        Set<String> wanted = words(question);
        List<Passage> readable = new ArrayList<>(passages.get(reader.brand()));
        if (reader.staff()) {
            readable.addAll(load(reader.brand() + "/staff", "manager-notes.md"));
        }
        return readable.stream()
                .filter(passage -> score(passage, wanted) > 0)
                .sorted(Comparator.comparingLong((Passage passage) -> score(passage, wanted)).reversed())
                .limit(3)
                .toList();
    }

    /** A word in the title counts twice. */
    private static long score(Passage passage, Set<String> wanted) {
        return 2 * words(passage.title()).stream().filter(wanted::contains).count()
                + words(passage.text()).stream().filter(wanted::contains).count();
    }

    private static Set<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("\\W+"))
                .filter(word -> !word.isEmpty() && !COMMON.contains(word))
                .map(word -> word.length() > 3 && word.endsWith("s") ? word.substring(0, word.length() - 1) : word)
                .collect(Collectors.toSet());
    }

    static String read(String path) {
        try (InputStream in = TestDocuments.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }
}
