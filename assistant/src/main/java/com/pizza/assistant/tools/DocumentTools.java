package com.pizza.assistant.tools;

import java.util.List;

import com.pizza.assistant.documents.Documents;
import com.pizza.assistant.documents.Passage;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.dao.DataAccessException;

/** Lets the AI look up menu, delivery, offers and rules, so it answers from our documents and not from its memory. */
public class DocumentTools {

    private final Documents documents;
    private final String brand;
    private final ToolLog log;

    DocumentTools(Documents documents, String brand, ToolLog log) {
        this.documents = documents;
        this.brand = brand;
        this.log = log;
    }

    @Tool(description = "Searches the menu, prices, delivery, payment, offers and refund rules. Use English keywords.")
    public List<Passage> searchDocuments(String keywords) {
        log.called("searchDocuments");
        try {
            List<Passage> found = documents.search(brand, keywords);
            found.forEach(passage -> log.used(passage.source()));
            return found;
        } catch (DataAccessException e) {
            log.unavailable("Document search", e);
            return List.of();
        }
    }
}
