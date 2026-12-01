package com.makerly.service.chat;

import com.makerly.dto.chat.PolicyIngestResponse;
import java.util.List;

public interface PolicyVectorGateway {
    List<String> searchPolicyChunks(String query, double similarityThreshold, int topK);
    PolicyIngestResponse ingestPolicies();
}
