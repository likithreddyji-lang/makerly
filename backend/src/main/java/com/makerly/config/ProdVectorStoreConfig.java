package com.makerly.config;

import com.makerly.service.chat.ClearableSimpleVectorStore;
import com.makerly.service.chat.PolicyDocumentLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Production vector store backed by in-memory SimpleVectorStore instead of external Qdrant.
 * Loads pre-embedded vector-store.json on startup (zero embedding API calls), or builds from
 * policy markdown files if vector-store.json is absent.
 */
@Configuration
@Profile("prod")
public class ProdVectorStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(ProdVectorStoreConfig.class);

    @Bean
    public VectorStore vectorStore(ObjectProvider<EmbeddingModel> embeddingModelProvider, AppProperties properties) {
        EmbeddingModel embeddingModel = embeddingModelProvider.getIfAvailable(ProdVectorStoreConfig::unconfiguredEmbeddingModel);
        ClearableSimpleVectorStore store = new ClearableSimpleVectorStore(embeddingModel);

        Path localFile = Path.of("src/main/resources/vector-store.json").toAbsolutePath().normalize();
        Resource classpathResource = new ClassPathResource("vector-store.json");

        if (Files.isRegularFile(localFile)) {
            store.load(localFile.toFile());
            log.info("Loaded {} policy chunks from local {}", store.size(), localFile);
            return store;
        }
        if (classpathResource.exists()) {
            store.load(classpathResource);
            log.info("Loaded {} policy chunks from classpath vector-store.json", store.size());
            return store;
        }

        String apiKey = properties.ai() != null ? properties.ai().geminiApiKey() : null;
        if (apiKey == null || apiKey.isBlank() || "not-configured".equals(apiKey)) {
            log.warn("vector-store.json not found and GEMINI_API_KEY is not configured; policy store starts empty.");
            return store;
        }

        String dir = properties.policies() != null ? properties.policies().dir() : "../docs/policies";
        PolicyDocumentLoader.LoadedPolicies loaded = PolicyDocumentLoader.loadPolicies(dir);
        store.add(loaded.documents());
        log.info("Built in-memory SimpleVectorStore from {} policy files ({} chunks)",
                loaded.fileNames().size(), loaded.documents().size());
        return store;
    }

    private static EmbeddingModel unconfiguredEmbeddingModel() {
        return new EmbeddingModel() {
            @Override
            public EmbeddingResponse call(EmbeddingRequest request) {
                throw new IllegalStateException("EmbeddingModel is not configured. Check GEMINI_API_KEY.");
            }

            @Override
            public float[] embed(Document document) {
                throw new IllegalStateException("EmbeddingModel is not configured. Check GEMINI_API_KEY.");
            }
        };
    }
}
