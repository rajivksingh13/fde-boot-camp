package com.pizza.assistant.documents;

import java.util.List;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * SEARCH=words. It knows word forms ("deliveries" finds "delivery"), but not meaning:
 * "something without meat" finds the chicken pizza, because its text contains the word "meat".
 */
@Repository
@Profile("search-words")
public class PostgresDocuments implements Documents {

    private final JdbcClient db;

    public PostgresDocuments(JdbcClient db) {
        this.db = db;
    }

    @Override
    public List<Passage> search(Reader reader, String question) {
        // The filter for brand and audience is part of the query. The model can't change it with any text.
        // plainto_tsquery wants all words to match. Replacing & with | makes one matching word enough,
        // and ts_rank puts the passage with the best matches first.
        return db.sql("""
                        SELECT p.source, p.title, p.text
                        FROM assistant.passages p,
                             CAST(replace(CAST(plainto_tsquery('english', :question) AS text), '&', '|') AS tsquery) q
                        WHERE p.words @@ q
                          AND p.brand = :brand
                          AND (p.audience = 'public' OR :staff)
                        ORDER BY ts_rank(p.words, q) DESC, p.id
                        LIMIT 3
                        """)
                .param("question", question)
                .param("brand", reader.brand())
                .param("staff", reader.staff())
                .query(Passage.class)
                .list();
    }
}
