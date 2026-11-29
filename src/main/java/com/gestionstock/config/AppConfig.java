package com.gestionstock.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Reads process environment first, then the project .env file for local desktop runs. */
public final class AppConfig {
    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);
    private static final Map<String, String> DOT_ENV = readDotEnv();

    private AppConfig() {}

    public static String get(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) value = DOT_ENV.get(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static Map<String, String> readDotEnv() {
        Path file = findEnvFile();
        if (file == null) return Map.of();
        Map<String, String> values = new HashMap<>();
        try {
            for (String line : Files.readAllLines(file)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int separator = trimmed.indexOf('=');
                if (separator < 1) continue;
                String key = trimmed.substring(0, separator).trim();
                String value = trimmed.substring(separator + 1).trim();
                if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                values.put(key, value);
            }
            LOG.info("Configuration locale chargée depuis {}", file.toAbsolutePath());
        } catch (IOException e) {
            LOG.warn("Impossible de lire le fichier .env local: {}", e.getMessage());
        }
        return Map.copyOf(values);
    }

    private static Path findEnvFile() {
        String configured = System.getenv("GESTION_STOCK_ENV");
        if (configured != null && !configured.isBlank()) {
            Path path = Path.of(configured).toAbsolutePath();
            if (Files.isRegularFile(path)) return path;
        }
        Path dir = Path.of("").toAbsolutePath();
        for (int i = 0; dir != null && i < 6; i++, dir = dir.getParent()) {
            Path candidate = dir.resolve(".env");
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return null;
    }
}
