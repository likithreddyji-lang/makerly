package com.makerly.service.chat;

import com.makerly.config.AppProperties;
import com.makerly.dto.chat.PolicyIngestResponse;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConfigurationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Policy RAG storage and retrieval backed by Qdrant in dev or SimpleVectorStore in prod.
 * Only indexes static Makerly policy files (zero PII).
 */
@Service
public class QdrantPolicyVectorGateway implements PolicyVectorGateway {

    private static final Logger log = LoggerFactory.getLogger(QdrantPolicyVectorGateway.class);

    private final VectorStore vectorStore;
    private final AppProperties properties;

    public QdrantPolicyVectorGateway(@Autowired(required = false) VectorStore vectorStore,
                                     AppProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    @Override
    public List<String> searchPolicyChunks(String query, double similarityThreshold, int topK) {
        ensureConfigured();
        SearchRequest req = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .build();
        try {
            List<Document> docs = vectorStore.similaritySearch(req);
            if (log.isDebugEnabled()) {
                log.debug("Policy RAG search for question='{}' (threshold={}, topK={}): {} hits",
                        query, similarityThreshold, topK, docs != null ? docs.size() : 0);
                if (docs != null) {
                    for (int i = 0; i < docs.size(); i++) {
                        Document d = docs.get(i);
                        log.debug("  hit[{}] score={} source={} chunkIndex={}",
                                i, d.getScore(), d.getMetadata().get("source"),
                                d.getMetadata().get("chunkIndex"));
                    }
                }
            }
            if (docs == null || docs.isEmpty()) {
                return List.of();
            }
            return docs.stream()
                    .map(Document::getText)
                    .filter(t -> t != null && !t.isBlank())
                    .toList();
        } catch (Exception e) {
            log.error("Policy vector search failed: {}", e.getMessage(), e);
            throw new BadRequestException("Policy search failed: " + extractSafeReason(e));
        }
    }

    @Override
    public PolicyIngestResponse ingestPolicies() {
        ensureConfigured();
        String dirStr = properties.policies() != null ? properties.policies().dir() : "../docs/policies";
        PolicyDocumentLoader.LoadedPolicies loaded = PolicyDocumentLoader.loadPolicies(dirStr);

        try {
            if (vectorStore instanceof ClearableSimpleVectorStore simpleStore) {
                simpleStore.clearAll();
            }
            vectorStore.add(loaded.documents());
        } catch (Exception e) {
            log.error("Policy vector ingestion failed: {}", e.getMessage(), e);
            throw new BadRequestException("Policy ingestion failed: " + extractSafeReason(e));
        }
        return new PolicyIngestResponse(loaded.fileNames().size(), loaded.documents().size(), loaded.fileNames());
    }

    private static String extractSafeReason(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null && cur.getCause() != cur) {
            cur = cur.getCause();
        }
        String msg = cur.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = t.getMessage();
        }
        if (msg == null || msg.isBlank()) {
            return "Unable to index policy vectors. Check Gemini embedding key and vector store configuration.";
        }
        return msg.length() > 240 ? msg.substring(0, 240) + "..." : msg;
    }

    private void ensureConfigured() {
        String key = properties.ai() != null ? properties.ai().geminiApiKey() : null;
        if (key == null || key.isBlank() || "not-configured".equals(key)) {
            throw new ConfigurationException("Gemini API key is missing. Set GEMINI_API_KEY in environment.");
        }
        if (vectorStore == null) {
            throw new ConfigurationException("VectorStore is not configured. Check vector store configuration and GEMINI_API_KEY.");
        }
    }
}
