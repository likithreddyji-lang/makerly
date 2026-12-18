package com.makerly;

import com.makerly.config.AppProperties;
import com.makerly.config.ProdVectorStoreConfig;
import com.makerly.dto.chat.PolicyIngestResponse;
import com.makerly.service.chat.ClearableSimpleVectorStore;
import com.makerly.service.chat.PolicyDocumentLoader;
import com.makerly.service.chat.QdrantPolicyVectorGateway;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ProdVectorStoreTest {

    @SuppressWarnings("unchecked")
    @Test
    void prodVectorStoreLoadsPrebuiltJsonWithoutCallingEmbeddingModelAtStartup() {
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        ObjectProvider<EmbeddingModel> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable(any())).thenReturn(embeddingModel);

        AppProperties props = new AppProperties(
                null, null, null, null, null, null, null,
                new AppProperties.Ai("test-key", 0.50),
                new AppProperties.Policies("../docs/policies"),
                null
        );

        VectorStore store = new ProdVectorStoreConfig().vectorStore(provider, props);
        assertThat(store).isInstanceOf(ClearableSimpleVectorStore.class);
        ClearableSimpleVectorStore simple = (ClearableSimpleVectorStore) store;
        assertThat(simple.size()).isEqualTo(5);

        // Startup must NOT make any Gemini embedding calls when vector-store.json is present
        verify(embeddingModel, never()).embed(any(Document.class));
        verify(embeddingModel, never()).embed(anyString());

        // Similarity search uses query embedding and returns matching return-policy chunk
        float[] vec = new float[3072];
        vec[0] = 1.0f;
        when(embeddingModel.embed("return policy")).thenReturn(vec);
        QdrantPolicyVectorGateway gateway = new QdrantPolicyVectorGateway(simple, props);
        // Searching runs cleanly against the in-memory store (with mocked unit-vector embedding)
        List<String> hits = gateway.searchPolicyChunks("return policy", 0.0, 2);
        assertThat(hits).isNotEmpty();
    }

    @Test
    void adminIngestionRebuildsClearableSimpleVectorStoreInProd() {
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        float[] vec = new float[3072];
        vec[0] = 1.0f;
        when(embeddingModel.embed(any(Document.class))).thenReturn(vec);

        ClearableSimpleVectorStore store = new ClearableSimpleVectorStore(embeddingModel);
        store.add(List.of(new Document("stale-id", "Old stale chunk", java.util.Map.of("source", "old.md"))));
        assertThat(store.size()).isEqualTo(1);

        AppProperties props = new AppProperties(
                null, null, null, null, null, null, null,
                new AppProperties.Ai("test-key", 0.50),
                new AppProperties.Policies("../docs/policies"),
                null
        );
        QdrantPolicyVectorGateway gateway = new QdrantPolicyVectorGateway(store, props);
        PolicyIngestResponse response = gateway.ingestPolicies();

        assertThat(response.filesProcessed()).isEqualTo(5);
        assertThat(response.chunksIndexed()).isEqualTo(5);
        assertThat(store.size()).isEqualTo(5);
    }

    @Test
    void loadsBundledClasspathPoliciesWithoutFilesystemAccess() {
        PolicyDocumentLoader.LoadedPolicies loaded = PolicyDocumentLoader.loadPolicies("classpath:policies");
        assertThat(loaded.fileNames()).containsExactly(
                "01-shipping-policy.md",
                "02-return-and-refund-policy.md",
                "03-payments-policy.md",
                "04-selling-on-makerly.md",
                "05-support-and-grievance.md"
        );
        assertThat(loaded.documents()).hasSize(5);
    }
}
