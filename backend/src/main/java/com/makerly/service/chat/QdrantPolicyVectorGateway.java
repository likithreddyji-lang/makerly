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
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Qdrant-backed policy RAG storage and retrieval. Only ingests static Makerly policy files (zero PII).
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
        String dirStr = properties.policies() != null && properties.policies().dir() != null
                ? properties.policies().dir() : "../docs/policies";
        Path policyDir = Path.of(dirStr).toAbsolutePath().normalize();

        List<Document> documents = new ArrayList<>();
        List<String> fileNames = new ArrayList<>();

        if (Files.isDirectory(policyDir)) {
            List<Path> files;
            try (Stream<Path> stream = Files.list(policyDir)) {
                files = stream
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".md"))
                        .sorted()
                        .toList();
            } catch (IOException e) {
                throw new BadRequestException("Failed to read policies directory.");
            }
            for (Path file : files) {
                String filename = file.getFileName().toString();
                try {
                    addPolicyFileChunks(filename, Files.readString(file, StandardCharsets.UTF_8), documents, fileNames);
                } catch (IOException e) {
                    throw new BadRequestException("Failed to read policy file: " + filename);
                }
            }
        } else {
            try {
                Resource[] resources = new PathMatchingResourcePatternResolver()
                        .getResources("classpath:policies/*.md");
                Arrays.sort(resources, Comparator.comparing(r -> Objects.toString(r.getFilename(), "")));
                for (Resource res : resources) {
                    String filename = res.getFilename() != null ? res.getFilename() : "policy.md";
                    String content = new String(res.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    addPolicyFileChunks(filename, content, documents, fileNames);
                }
            } catch (IOException e) {
                throw new BadRequestException("Policies directory not found and classpath policies failed to load.");
            }
        }

        if (fileNames.isEmpty()) {
            throw new BadRequestException("No policy markdown files found in " + policyDir);
        }

        try {
            vectorStore.add(documents);
        } catch (Exception e) {
            log.error("Policy vector ingestion into Qdrant failed: {}", e.getMessage(), e);
            throw new BadRequestException("Policy ingestion failed: " + extractSafeReason(e));
        }
        return new PolicyIngestResponse(fileNames.size(), documents.size(), fileNames);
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
            return "Unable to index policy vectors in Qdrant. Check Gemini embedding key and Qdrant collection dimensions.";
        }
        return msg.length() > 240 ? msg.substring(0, 240) + "..." : msg;
    }

    private static void addPolicyFileChunks(String filename,
                                            String content,
                                            List<Document> documents,
                                            List<String> fileNames) {
        fileNames.add(filename);
        List<String> chunks = chunkMarkdown(content);
        for (int i = 0; i < chunks.size(); i++) {
            String deterministicId = UUID.nameUUIDFromBytes((filename + "#" + i).getBytes(StandardCharsets.UTF_8)).toString();
            Map<String, Object> metadata = Map.of(
                    "source", filename,
                    "chunkIndex", i,
                    "draft", true
            );
            documents.add(new Document(deterministicId, chunks.get(i), metadata));
        }
    }

    private void ensureConfigured() {
        String key = properties.ai() != null ? properties.ai().geminiApiKey() : null;
        if (key == null || key.isBlank() || "not-configured".equals(key)) {
            throw new ConfigurationException("Gemini API key is missing. Set GEMINI_API_KEY in environment.");
        }
        if (vectorStore == null) {
            throw new ConfigurationException("Qdrant VectorStore is not configured. Check QDRANT_HOST and QDRANT_PORT.");
        }
    }

    private static List<String> chunkMarkdown(String content) {
        String[] sections = content.split("(?m)^(?=## )");
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String section : sections) {
            String trimmed = section.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (current.length() + trimmed.length() > 900 && !current.isEmpty()) {
                result.add(current.toString().trim());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append("\n\n");
            }
            current.append(trimmed);
        }
        if (!current.isEmpty()) {
            result.add(current.toString().trim());
        }
        return result;
    }
}
