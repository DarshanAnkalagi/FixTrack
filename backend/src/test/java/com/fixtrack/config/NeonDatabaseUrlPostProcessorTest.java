package com.fixtrack.config;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class NeonDatabaseUrlPostProcessorTest {

    @Test
    void convertsNeonPostgresUriIntoJdbcProperties() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "postgresql://neondb_owner:my%40secret@ep-winter-lab.ap-southeast-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require");

        assertEquals("jdbc:postgresql://ep-winter-lab.ap-southeast-1.aws.neon.tech/neondb?sslmode=require",
                parsed.get("spring.datasource.url"));
        assertEquals("neondb_owner", parsed.get("spring.datasource.username"));
        assertEquals("my@secret", parsed.get("spring.datasource.password"));
    }

    @Test
    void leavesJdbcUrlsUntouched() {
        Map<String, Object> parsed = NeonDatabaseUrlPostProcessor.parsePostgresUri(
                "jdbc:postgresql://localhost:5433/fixtrack");
        assertTrue(parsed.isEmpty());
    }
}
