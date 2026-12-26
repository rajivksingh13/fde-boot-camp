package com.pizza.assistant.documents;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * SEARCH=meaning. Turns the question into numbers and finds the passages with the most similar numbers.
 * The filter for brand and audience is the same as in the search by words.
 */
@Repository
@Profile("search-meaning")
@Order(2) // after DocumentLoader
public class VectorDocuments implements Documents, ApplicationRunner {

    /** 0 means the same meaning, 1 means nothing in common. */
    private static final double TOO_FAR = 0.95;

    private static final Logger log = LoggerFactory.getLogger(VectorDocuments.class);

    private record Content(String hash, String text) {
    }

    private final JdbcClient db;
    private final Embeddings embeddings;

    public VectorDocuments(JdbcClient db, Embeddings embeddings) {
        this.db = db;
        this.embeddings = embeddings;
    }

    @Override
    public void run(ApplicationArguments args) {
        refresh();
    }

    /** Calculates the missing vectors only. A passage that hasn't changed already has one. */
    @Override
    public void refresh() {
        List<Content> missing = db.sql("""
                        SELECT DISTINCT p.content_hash AS hash, p.title || ': ' || p.text AS text
                        FROM assistant.passages p
                        WHERE NOT EXISTS (SELECT 1 FROM assistant.vectors v
                                          WHERE v.content_hash = p.content_hash AND v.model = :model)
                        """)
                .param("model", embeddings.model())
                .query(Content.class)
                .list();
        if (!missing.isEmpty()) {
            List<float[]> vectors = embeddings.of(missing.stream().map(Content::text).toList());
            for (int i = 0; i < missing.size(); i++) {
                db.sql("""
                                INSERT INTO assistant.vectors (model, content_hash, embedding)
                                VALUES (:model, :hash, CAST(:vector AS public.vector))
                                ON CONFLICT DO NOTHING
                                """) // another copy may have been faster
                        .param("model", embeddings.model())
                        .param("hash", missing.get(i).hash())
                        .param("vector", asText(vectors.get(i)))
                        .update();
            }
        }
        log.info("Search by meaning: {} new vectors from {}", missing.size(), embeddings.model());
    }

    @Override
    public List<Passage> search(Reader reader, String question) {
        String vector = asText(embeddings.of(List.of(question)).getFirst());
        return db.sql("""
                        SELECT p.source, p.title, p.text
                        FROM assistant.passages p
                        JOIN assistant.vectors v ON v.content_hash = p.content_hash AND v.model = :model
                        WHERE p.brand = :brand
                          AND (p.audience = 'public' OR :staff)
                          AND v.embedding OPERATOR(public.<=>) CAST(:vector AS public.vector) < :limit
                        ORDER BY v.embedding OPERATOR(public.<=>) CAST(:vector AS public.vector)
                        LIMIT 4
                        """)
                .param("model", embeddings.model())
                .param("brand", reader.brand())
                .param("staff", reader.staff())
                .param("vector", vector)
                .param("limit", TOO_FAR)
                .query(Passage.class)
                .list();
    }

    /** The way pgvector reads a vector: [0.12,-0.5,0.33] */
    private static String asText(float[] vector) {
        StringBuilder text = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            text.append(i == 0 ? "" : ",").append(vector[i]);
        }
        return text.append(']').toString();
    }
}
