package com.makerly.service.chat;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;

/**
 * SimpleVectorStore extension allowing full in-memory rebuilds on admin policy re-ingestion.
 */
public class ClearableSimpleVectorStore extends SimpleVectorStore {

    public ClearableSimpleVectorStore(EmbeddingModel embeddingModel) {
        super(SimpleVectorStore.builder(embeddingModel));
    }

    public void clearAll() {
        this.store.clear();
    }

    public int size() {
        return this.store.size();
    }
}
