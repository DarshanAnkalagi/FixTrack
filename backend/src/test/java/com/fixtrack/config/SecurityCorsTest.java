package com.fixtrack.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import static org.junit.jupiter.api.Assertions.*;

class SecurityCorsTest {

    @Test
    void parsesCommaSeparatedOriginsAndStripsTrailingSlashes() {
        SecurityConfig config = new SecurityConfig();
        CorsConfigurationSource source = config.corsConfigurationSource(
                "https://fixtrack.vercel.app/, http://localhost:4173 , http://localhost:5173/");

        MockHttpServletRequest req = new MockHttpServletRequest("OPTIONS", "/api/products");
        CorsConfiguration cors = source.getCorsConfiguration(req);

        assertNotNull(cors);
        assertEquals("https://fixtrack.vercel.app", cors.checkOrigin("https://fixtrack.vercel.app"));
        assertEquals("http://localhost:4173", cors.checkOrigin("http://localhost:4173"));
        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
        assertNull(cors.checkOrigin("https://evil.example.com"));
    }
}
