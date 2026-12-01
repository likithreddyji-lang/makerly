package com.makerly;

import com.makerly.config.AppProperties;
import com.makerly.dto.chat.PolicyIngestResponse;
import com.makerly.service.chat.QdrantPolicyVectorGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PolicyIngestionUnitTest {

    @Test
    void ingestsAllFiveDraftPolicyFilesFromDocsPolicies() {
        VectorStore vectorStore = mock(VectorStore.class);
        AppProperties props = new AppProperties(
                null, null, null, null, null, null, null,
                new AppProperties.Ai("test-key", 0.65),
                new AppProperties.Policies("../docs/policies"),
                null
        );

        QdrantPolicyVectorGateway gateway = new QdrantPolicyVectorGateway(vectorStore, props);
        PolicyIngestResponse response = gateway.ingestPolicies();

        assertThat(response.filesProcessed()).isEqualTo(5);
        assertThat(response.chunksIndexed()).isGreaterThanOrEqualTo(5);
        assertThat(response.files()).containsExactly(
                "01-shipping-policy.md",
                "02-return-and-refund-policy.md",
                "03-payments-policy.md",
                "04-selling-on-makerly.md",
                "05-support-and-grievance.md"
        );

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        assertThat(captor.getValue()).allSatisfy(doc -> {
            assertThat(doc.getMetadata()).containsEntry("draft", true);
            assertThat(doc.getText()).isNotBlank();
        });
    }
}
