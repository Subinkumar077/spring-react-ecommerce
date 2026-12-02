package com.api_gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {
    private final CorsConfigurationSource corsSource = new SecurityConfig().corsConfigurationSource();

    @Test
    void allowsConfiguredLocalFrontendAndApiMethods() {
        MockHttpServletRequest request = request("http://localhost:5173");
        CorsConfiguration cors = corsSource.getCorsConfiguration(request);

        assertNotNull(cors);
        assertTrue(cors.checkOrigin("http://localhost:5173") != null);
        assertTrue(cors.getAllowedMethods().containsAll(java.util.List.of("PUT", "POST")));
        assertEquals(2, cors.checkHeaders(java.util.List.of("Authorization", "Content-Type")).size());
        assertFalse(Boolean.TRUE.equals(cors.getAllowCredentials()));
    }

    @Test
    void doesNotAllowUnconfiguredFrontendOrigin() {
        CorsConfiguration cors = corsSource.getCorsConfiguration(request("http://localhost:3000"));
        assertNotNull(cors);
        assertNull(cors.checkOrigin("http://localhost:3000"));
    }

    private MockHttpServletRequest request(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/product");
        request.addHeader("Origin", origin);
        return request;
    }
}
