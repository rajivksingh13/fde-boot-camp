package com.pizza.assistant.tools;

import java.util.List;

import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.documents.Passage;
import com.pizza.assistant.documents.Reader;
import org.springframework.ai.tool.annotation.Tool;

/** Lets the AI look up menu, delivery, offers and rules, so it answers from our documents and not from its memory. */
public class DocumentTools {

    private final Documents documents;
    private final Reader reader;
    private final ToolLog log;

    DocumentTools(Documents documents, Reader reader, ToolLog log) {
        this.documents = documents;
        this.reader = reader;
        this.log = log;
    }

    @Tool(description = "Searches the menu, prices, delivery, payment, offers and refund rules. Use a short English sentence or keywords.")
    public List<Passage> searchDocuments(String keywords) {
        log.called("searchDocuments");
        try {
            List<Passage> found = log.fact(documents.search(reader, keywords));
            found.forEach(passage -> log.used(passage.source()));
            return found;
        } catch (RuntimeException e) { // the database, or the model that calculates the vectors
            log.unavailable("Document search", e);
            return List.of();
        }
    }
}
