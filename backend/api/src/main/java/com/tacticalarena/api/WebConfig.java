package com.tacticalarena.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;
import java.util.List;

/**
 * HTTP rules for every {@code /api} response.
 * <ul>
 *   <li><b>Never cached.</b> A room view carries the caller's own sealed orders, keyed only by the seat-token header, and
 *   a CDN in front of the API (the web app's proxy) may honour caching headers. {@code no-store} keeps every response
 *   per request.</li>
 *   <li><b>Cross-origin browsers: off unless listed.</b> The web app calls the API through its own {@code /api} proxy, so
 *   browsers never need CORS. {@code tactical-arena.cors.allowed-origins} (comma-separated, exact origins) opens the
 *   API to other origins only when someone deliberately lists them.</li>
 * </ul>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final List<String> allowedOrigins;

    public WebConfig(@Value("${tactical-arena.cors.allowed-origins:}") String allowedOrigins) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList();
        for (String origin : this.allowedOrigins) {
            if (origin.equals("*") || origin.endsWith("/")) {
                throw new IllegalArgumentException("tactical-arena.cors.allowed-origins takes exact origins such as https://example.com, not " + origin);
            }
        }
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
                return true;
            }
        }).addPathPatterns("/api/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (allowedOrigins.isEmpty()) return;
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins.toArray(String[]::new))
                .allowedMethods("GET", "POST")
                .allowedHeaders("Content-Type", "Accept-Language", "X-Seat-Token")
                .maxAge(600);
    }
}
