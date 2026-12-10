package com.makerly.service.chat;

import com.makerly.config.DotenvEnvironmentPostProcessor;
import org.springframework.ai.google.genai.GoogleGenAiEmbeddingConnectionDetails;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingModel;
import org.springframework.ai.google.genai.text.GoogleGenAiTextEmbeddingOptions;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * CLI generator that embeds Makerly policy markdown files with Gemini and saves
 * Spring AI SimpleVectorStore JSON to src/main/resources/vector-store.json.
 */
public final class PolicyVectorStoreGenerator {

    private PolicyVectorStoreGenerator() {}

    public static void main(String[] args) throws Exception {
        Map<String, Object> dotenv = DotenvEnvironmentPostProcessor.loadFirstEnvMap();

        String apiKey = resolveSetting("GEMINI_API_KEY", dotenv, "");
        if (apiKey.isBlank() || "not-configured".equals(apiKey)) {
            throw new IllegalStateException("GEMINI_API_KEY must be set in environment or .env to generate vector-store.json.");
        }

        String model = resolveSetting("GEMINI_EMBEDDING_MODEL", dotenv, "gemini-embedding-001");
        int dimensions = Integer.parseInt(resolveSetting("GEMINI_EMBEDDING_DIMENSIONS", dotenv, "3072"));
        String policiesDir = resolveSetting("POLICIES_DIR", dotenv, "../docs/policies");

        Path outPath = resolveOutputPath(args.length > 0 ? args[0] : null);
        if (outPath.getParent() != null) {
            Files.createDirectories(outPath.getParent());
        }

        GoogleGenAiEmbeddingConnectionDetails conn = GoogleGenAiEmbeddingConnectionDetails.builder()
                .apiKey(apiKey)
                .build();
        GoogleGenAiTextEmbeddingOptions options = GoogleGenAiTextEmbeddingOptions.builder()
                .model(model)
                .dimensions(dimensions)
                .build();
        GoogleGenAiTextEmbeddingModel embeddingModel = new GoogleGenAiTextEmbeddingModel(conn, options);

        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        PolicyDocumentLoader.LoadedPolicies loaded = PolicyDocumentLoader.loadPolicies(policiesDir);
        store.add(loaded.documents());
        store.save(outPath.toFile());

        System.out.printf("Generated %s from %d policy files (%d chunks) using %s (%d dims).%n",
                outPath, loaded.fileNames().size(), loaded.documents().size(), model, dimensions);
    }

    private static String resolveSetting(String key, Map<String, Object> dotenv, String defaultValue) {
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        Object fromFile = dotenv.get(key);
        if (fromFile != null && !fromFile.toString().isBlank()) {
            return fromFile.toString().trim();
        }
        return defaultValue;
    }

    private static Path resolveOutputPath(String explicitArg) {
        if (explicitArg != null && !explicitArg.isBlank()) {
            return Path.of(explicitArg).toAbsolutePath().normalize();
        }
        Path backendDir = Path.of("backend/src/main/resources").toAbsolutePath().normalize();
        if (Files.isDirectory(backendDir)) {
            return backendDir.resolve("vector-store.json");
        }
        return Path.of("src/main/resources/vector-store.json").toAbsolutePath().normalize();
    }
}
