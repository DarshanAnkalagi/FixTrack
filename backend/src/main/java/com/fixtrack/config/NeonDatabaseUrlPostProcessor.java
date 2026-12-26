package com.fixtrack.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Normalizes Neon-style PostgreSQL connection strings (postgresql://user:pass@host/db?sslmode=require)
 * into Spring Boot JDBC properties (spring.datasource.url, username, password) when DB_URL/DATABASE_URL
 * is pasted directly from Neon, without modifying standard jdbc:postgresql:// configurations.
 */
public class NeonDatabaseUrlPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        String raw = firstNonBlank(env.getProperty("DB_URL"), env.getProperty("DATABASE_URL"));
        if (raw == null) {
            return;
        }
        Map<String, Object> overrides = parsePostgresUri(raw);
        if (!overrides.isEmpty()) {
            env.getPropertySources().addFirst(new MapPropertySource("neonDatabaseUrlOverrides", overrides));
        }
    }

    static Map<String, Object> parsePostgresUri(String rawUrl) {
        String trimmed = rawUrl == null ? "" : rawUrl.trim();
        if (!trimmed.startsWith("postgresql://") && !trimmed.startsWith("postgres://")) {
            return Map.of();
        }
        URI uri = URI.create(trimmed);
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            return Map.of();
        }

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(':').append(uri.getPort());
        }
        String path = uri.getRawPath();
        jdbc.append((path == null || path.isBlank()) ? "/neondb" : path);

        String query = uri.getRawQuery();
        String cleaned = "";
        if (query != null && !query.isBlank()) {
            // Strip channel_binding parameter if present so pgjdbc connects consistently
            cleaned = java.util.Arrays.stream(query.split("&"))
                    .filter(p -> !p.startsWith("channel_binding="))
                    .reduce((a, b) -> a + "&" + b)
                    .orElse("");
        }
        boolean isLocalHost = "localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost());
        if (!cleaned.contains("sslmode=") && !isLocalHost) {
            cleaned = cleaned.isBlank() ? "sslmode=require" : cleaned + "&sslmode=require";
        }
        if (!cleaned.isBlank()) {
            jdbc.append('?').append(cleaned);
        }

        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", jdbc.toString());

        String userInfo = uri.getRawUserInfo();
        if (userInfo != null && !userInfo.isBlank()) {
            int sep = userInfo.indexOf(':');
            if (sep > 0) {
                props.put("spring.datasource.username", decode(userInfo.substring(0, sep)));
                props.put("spring.datasource.password", decode(userInfo.substring(sep + 1)));
            } else {
                props.put("spring.datasource.username", decode(userInfo));
            }
        }
        return props;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }
}
