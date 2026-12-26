package com.fixtrack.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Normalizes Neon PostgreSQL connection strings (whether pasted as postgresql://user:pass@...,
 * postgres://user:pass@..., or jdbc:postgresql://user:pass@...) into clean Spring Boot JDBC
 * properties (spring.datasource.*), and routes Flyway migrations to the direct non-pooler host
 * when a Neon -pooler endpoint is provided.
 */
public class NeonDatabaseUrlPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        String raw = firstNonBlank(env.getProperty("DB_URL"), env.getProperty("DATABASE_URL"));
        if (raw == null) {
            return;
        }
        String fallbackUser = env.getProperty("DB_USERNAME");
        String fallbackPass = env.getProperty("DB_PASSWORD");
        String explicitUnpooled = firstNonBlank(env.getProperty("FLYWAY_URL"), env.getProperty("DATABASE_URL_UNPOOLED"));

        Map<String, Object> overrides = parsePostgresUri(raw, fallbackUser, fallbackPass, explicitUnpooled);
        if (!overrides.isEmpty()) {
            env.getPropertySources().addFirst(new MapPropertySource("neonDatabaseUrlOverrides", overrides));
        }
    }

    static Map<String, Object> parsePostgresUri(String rawUrl) {
        return parsePostgresUri(rawUrl, null, null, null);
    }

    static Map<String, Object> parsePostgresUri(
            String rawUrl, String fallbackUser, String fallbackPass, String explicitUnpooled) {
        String trimmed = rawUrl == null ? "" : rawUrl.trim();
        String withoutJdbc = trimmed.startsWith("jdbc:") ? trimmed.substring(5) : trimmed;
        if (!withoutJdbc.startsWith("postgresql://") && !withoutJdbc.startsWith("postgres://")) {
            return Map.of();
        }

        URI uri = URI.create(withoutJdbc);
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            return Map.of();
        }

        String cleanedQuery = cleanQuery(uri.getRawQuery(), uri.getHost());
        String jdbcUrl = buildJdbcUrl(uri.getHost(), uri.getPort(), uri.getRawPath(), cleanedQuery);

        // If user already passed standard jdbc:postgresql://host/db without user:pass@, channel_binding=, or -pooler,
        // keep Spring's normal property resolution unless normalization is needed.
        boolean hadJdbcPrefix = trimmed.startsWith("jdbc:");
        boolean hasUserInfo = uri.getRawUserInfo() != null && !uri.getRawUserInfo().isBlank();
        boolean isNeonPooler = uri.getHost().contains("-pooler.");
        boolean changedUrl = !hadJdbcPrefix || !trimmed.equals(jdbcUrl);

        if (!changedUrl && !hasUserInfo && !isNeonPooler && (explicitUnpooled == null || explicitUnpooled.isBlank())) {
            return Map.of();
        }

        Map<String, Object> props = new HashMap<>();
        props.put("spring.datasource.url", jdbcUrl);

        String resolvedUser = fallbackUser;
        String resolvedPass = fallbackPass;
        if (hasUserInfo) {
            String userInfo = uri.getRawUserInfo();
            int sep = userInfo.indexOf(':');
            if (sep > 0) {
                resolvedUser = decode(userInfo.substring(0, sep));
                resolvedPass = decode(userInfo.substring(sep + 1));
            } else {
                resolvedUser = decode(userInfo);
            }
            if (resolvedUser != null) {
                props.put("spring.datasource.username", resolvedUser);
            }
            if (resolvedPass != null) {
                props.put("spring.datasource.password", resolvedPass);
            }
        }

        // Flyway should connect directly (without PgBouncer -pooler) for DDL & locking reliability on Neon
        if (explicitUnpooled != null && !explicitUnpooled.isBlank()) {
            Map<String, Object> unpooled = parsePostgresUri(explicitUnpooled, resolvedUser, resolvedPass, null);
            String flywayJdbc = (String) unpooled.getOrDefault("spring.datasource.url", explicitUnpooled);
            props.put("spring.flyway.url", flywayJdbc);
            if (resolvedUser != null && !resolvedUser.isBlank()) {
                props.put("spring.flyway.user", resolvedUser);
            }
            if (resolvedPass != null && !resolvedPass.isBlank()) {
                props.put("spring.flyway.password", resolvedPass);
            }
        } else if (isNeonPooler) {
            String directHost = uri.getHost().replace("-pooler.", ".");
            String flywayJdbc = buildJdbcUrl(directHost, uri.getPort(), uri.getRawPath(), cleanedQuery);
            props.put("spring.flyway.url", flywayJdbc);
            if (resolvedUser != null && !resolvedUser.isBlank()) {
                props.put("spring.flyway.user", resolvedUser);
            }
            if (resolvedPass != null && !resolvedPass.isBlank()) {
                props.put("spring.flyway.password", resolvedPass);
            }
        }

        return props;
    }

    private static String cleanQuery(String rawQuery, String host) {
        String cleaned = "";
        if (rawQuery != null && !rawQuery.isBlank()) {
            cleaned = Arrays.stream(rawQuery.split("&"))
                    .filter(p -> !p.startsWith("channel_binding="))
                    .reduce((a, b) -> a + "&" + b)
                    .orElse("");
        }
        boolean isLocalHost = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        if (!cleaned.contains("sslmode=") && !isLocalHost) {
            cleaned = cleaned.isBlank() ? "sslmode=require" : cleaned + "&sslmode=require";
        }
        return cleaned;
    }

    private static String buildJdbcUrl(String host, int port, String rawPath, String cleanedQuery) {
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(host);
        if (port > 0) {
            jdbc.append(':').append(port);
        }
        jdbc.append((rawPath == null || rawPath.isBlank()) ? "/neondb" : rawPath);
        if (cleanedQuery != null && !cleanedQuery.isBlank()) {
            jdbc.append('?').append(cleanedQuery);
        }
        return jdbc.toString();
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
