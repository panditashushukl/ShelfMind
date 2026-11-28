package com.shuklaji.backend.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Google Gemini embeddings. Query embeddings are cached (LRU) so one question costs one API call. */
@Service
@Slf4j
public class EmbeddingService {

    static final int QUERY_CACHE_SIZE = 200;

    private final EmbeddingModel embeddingModel;

    private final Map<String, List<Double>> queryCache = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Double>> eldest) {
            return size() > QUERY_CACHE_SIZE;
        }
    };

    public EmbeddingService(EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    static String normalise(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /**
     * Cached embedding for a user query; null when Gemini fails.
     */
    public List<Double> embedQuery(String query) {
        String key = normalise(query);
        synchronized (queryCache) {
            List<Double> hit = queryCache.get(key);
            if (hit != null) return hit;
        }
        List<Double> embedding = embed(key);
        if (embedding != null && !embedding.isEmpty()) {
            synchronized (queryCache) {
                queryCache.put(key, embedding);
            }
        }
        return embedding;
    }

    /** Uncached embedding (used when indexing documents); null when Gemini fails. */
    public List<Double> embed(String text) {
        try {
            float[] vector = embeddingModel.embed(text);
            if (vector == null || vector.length == 0) {
                return null;
            }
            List<Double> embedding = new ArrayList<>(vector.length);
            for (float f : vector) {
                embedding.add((double) f);
            }
            return embedding;
        } catch (Exception e) {
            log.error("Gemini embedding failed: {}", e.getMessage());
            return null;
        }
    }
}
