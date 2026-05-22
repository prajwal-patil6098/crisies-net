package com.crisisnet.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

/**
 * CORS Configuration
 *
 * Without this, the browser blocks Fetch API calls from the frontend
 * (served on file:// or localhost:5500) to the Spring Boot backend
 * on localhost:8080 due to the Same-Origin Policy.
 *
 * We allow ALL origins here for local development convenience.
 * In a production deployment, replace "*" with the specific
 * frontend domain, e.g. "https://crisisnet.yourdomain.com".
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")          // Apply to all API endpoints
                .allowedOrigins("*")            // Allow any origin (dev mode)
                .allowedMethods(               // Permit standard HTTP verbs
                        "GET", "POST", "PUT", "DELETE", "OPTIONS"
                )
                .allowedHeaders("*")            // Accept any request headers
                .maxAge(3600);                  // Cache preflight response for 1 hour
    }
}