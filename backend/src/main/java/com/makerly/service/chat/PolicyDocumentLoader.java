package com.makerly.service.chat;

import com.makerly.exception.BadRequestException;
import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Shared loader and chunker for Makerly's static policy markdown files.
 */
public final class PolicyDocumentLoader {

    public record LoadedPolicies(List<String> fileNames, List<Document> documents) {}

    private PolicyDocumentLoader() {}

    public static LoadedPolicies loadPolicies(String configuredDir) {
        String dirStr = (configuredDir != null && !configuredDir.isBlank()) ? configuredDir : "../docs/policies";
        Path policyDir = resolvePolicyDirectory(dirStr);

        List<Document> documents = new ArrayList<>();
        List<String> fileNames = new ArrayList<>();

        if (policyDir != null) {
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
            throw new BadRequestException("No policy markdown files found.");
        }
        return new LoadedPolicies(fileNames, documents);
    }

    private static Path resolvePolicyDirectory(String dirStr) {
        for (String candidate : List.of(dirStr, "docs/policies", "../docs/policies")) {
            Path p = Path.of(candidate).toAbsolutePath().normalize();
            if (Files.isDirectory(p)) {
                return p;
            }
        }
        return null;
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
        if (result.isEmpty() && !content.isBlank()) {
            result.add(content.trim());
        }
        return result;
    }
}
