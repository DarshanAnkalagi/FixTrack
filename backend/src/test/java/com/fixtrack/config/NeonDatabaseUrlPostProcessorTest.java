package com.fixtrack.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import java.io.InputStream;
import java.net.URL;
import java.util.Enumeration;
import java.util.Map;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class NeonDatabaseUrlPostProcessorTest {

    @Test
    void convertsNeonPostgresUriIntoJdbcPropertiesAndDirectFlywayUrl() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "postgresql://neondb_owner:my%40secret@ep-winter-lab-pooler.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");

        assertEquals("jdbc:postgresql://ep-winter-lab-pooler.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.datasource.url"));
        assertEquals("jdbc:postgresql://ep-winter-lab.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.flyway.url"));
        assertEquals("neondb_owner", parsed.get("spring.datasource.username"));
        assertEquals("my@secret", parsed.get("spring.datasource.password"));
        assertEquals("neondb_owner", parsed.get("spring.flyway.user"));
        assertEquals("my@secret", parsed.get("spring.flyway.password"));
    }

    @Test
    void handlesJdbcPrefixedNeonUriContainingUserInfo() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "jdbc:postgresql://neondb_owner:secret123@ep-winter-lab-pooler.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");

        assertEquals("jdbc:postgresql://ep-winter-lab-pooler.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.datasource.url"));
        assertEquals("jdbc:postgresql://ep-winter-lab.c-6.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.flyway.url"));
        assertEquals("neondb_owner", parsed.get("spring.datasource.username"));
        assertEquals("secret123", parsed.get("spring.datasource.password"));
    }

    @Test
    void supportsPostgresSchemeAndAppendsSslModeWhenMissing() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "postgres://neondb_owner:pass@ep-demo.aws.neon.tech/neondb");

        assertEquals("jdbc:postgresql://ep-demo.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.datasource.url"));
        assertEquals("neondb_owner", parsed.get("spring.datasource.username"));
        assertEquals("pass", parsed.get("spring.datasource.password"));
    }

    @Test
    void leavesCleanJdbcUrlsUntouched() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "jdbc:postgresql://localhost:5433/fixtrack");
        assertTrue(parsed.isEmpty());
    }

    @Test
    void registeredViaSpringFactoriesAndOverridesEnvironment() throws Exception {
        boolean found = false;
        Enumeration<URL> urls = getClass().getClassLoader().getResources("META-INF/spring.factories");
        while (urls.hasMoreElements()) {
            Properties props = new Properties();
            try (InputStream in = urls.nextElement().openStream()) {
                props.load(in);
            }
            String val = props.getProperty("org.springframework.boot.env.EnvironmentPostProcessor", "");
            if (val.contains(NeonDatabaseUrlPostProcessor.class.getName())) {
                found = true;
                break;
            }
        }
        assertTrue(found, "NeonDatabaseUrlPostProcessor must be registered in META-INF/spring.factories");

        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addLast(new MapPropertySource("test", Map.of(
                "DB_URL", "jdbc:postgresql://neondb_owner:pw123@ep-test-pooler.aws.neon.tech/neondb?sslmode=require"
        )));
        new NeonDatabaseUrlPostProcessor().postProcessEnvironment(env, new SpringApplication());

        assertEquals("jdbc:postgresql://ep-test-pooler.aws.neon.tech/neondb?sslmode=require",
                env.getProperty("spring.datasource.url"));
        assertEquals("jdbc:postgresql://ep-test.aws.neon.tech/neondb?sslmode=require",
                env.getProperty("spring.flyway.url"));
        assertEquals("neondb_owner", env.getProperty("spring.datasource.username"));
        assertEquals("pw123", env.getProperty("spring.datasource.password"));
    }
}
