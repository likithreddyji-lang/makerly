package com.makerly.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads local .env files (from working directory or parent repo root) for non-test runs.
 * Empty placeholders in .env are skipped so application.yml defaults or OS env vars remain intact.
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "makerlyDotenv";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.acceptsProfiles(Profiles.of("test"))) {
            return;
        }
        Map<String, Object> loaded = loadFirstEnvMap();
        if (loaded.isEmpty()) {
            return;
        }

        MapPropertySource source = new MapPropertySource(PROPERTY_SOURCE_NAME, loaded);
        if (environment.getPropertySources().contains("systemEnvironment")) {
            environment.getPropertySources().addAfter("systemEnvironment", source);
        } else if (environment.getPropertySources().contains("systemProperties")) {
            environment.getPropertySources().addAfter("systemProperties", source);
        } else {
            environment.getPropertySources().addLast(source);
        }
    }

    public static Map<String, Object> loadFirstEnvMap() {
        Path envFile = findEnvFile();
        if (envFile == null) {
            return Map.of();
        }
        return parseEnvFile(envFile);
    }

    private static Path findEnvFile() {
        for (String candidate : List.of(".env", "../.env")) {
            Path p = Path.of(candidate).toAbsolutePath().normalize();
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return null;
    }

    private static Map<String, Object> parseEnvFile(Path envFile) {
        Map<String, Object> map = new LinkedHashMap<>();
        try {
            for (String rawLine : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                // Skip empty placeholders so defaults or real OS secrets are not clobbered
                if (!value.isEmpty()) {
                    map.put(key, value);
                }
            }
        } catch (IOException ignored) {
            // Fall back to standard environment configuration
        }
        return map;
    }
}
