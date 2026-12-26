package com.pizza.assistant.documents;

import java.util.List;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** The real embedding model, through Spring AI. */
@Component
@Profile("gemini & search-meaning")
public class GeminiEmbeddings implements Embeddings {

    private final EmbeddingModel gemini;
    private final String name;

    public GeminiEmbeddings(EmbeddingModel gemini,
                            @Value("${spring.ai.google.genai.embedding.text.model}") String name) {
        this.gemini = gemini;
        this.name = name;
    }

    @Override
    public String model() {
        return name;
    }

    @Override
    public List<float[]> of(List<String> texts) {
        return gemini.embed(texts);
    }
}
