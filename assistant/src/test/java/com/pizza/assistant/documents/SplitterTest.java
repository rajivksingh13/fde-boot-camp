package com.pizza.assistant.documents;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class SplitterTest {

    @Test
    void everySecondLevelHeadingIsOnePassage() {
        String markdown = "# Menu\nIntro\n\n## Cola\n40 rupees.\n\n## Empty\n\n## Soda\n50 rupees.\nCold.\n";

        assertEquals(List.of(new Passage("menu.md", "Cola", "40 rupees."),
                new Passage("menu.md", "Soda", "50 rupees.\nCold.")), Splitter.split("menu.md", markdown));
    }
}
