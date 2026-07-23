package com.fintech.urls.controller;
import com.fintech.urls.entity.UrlMapping;
import com.fintech.urls.event.UrlAccessedEvent;
import com.fintech.urls.service.UrlShortenerService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * HTTP surface.
 *
 * <ul>
 *   <li>{@code POST /api/urls} — create a short code.</li>
 *   <li>{@code GET  /{shortCode}} — 302-redirect + fire async analytics event.</li>
 * </ul>
 */
@RestController //routes requests to methods, serializes responses to JSON
@RequiredArgsConstructor  //generates constructor for final fields (service, publisher)
@CrossOrigin(origins = {"http://localhost:8080", "http://127.0.0.1:8080"}) //allow local dev frontend to call this backend
public class UrlRedirectController {

    private final UrlShortenerService service;
    private final ApplicationEventPublisher publisher;

    @Value("${app.base-url}") //read from application.properties (or env var) the base URL for short links
    private String baseUrl;

    // ------------------------------------------------------------------
    // Write
    // ------------------------------------------------------------------
    @PostMapping("/api/urls") //maps POST requests to /api/urls to this method
    public ResponseEntity<Map<String, Object>> create(@RequestBody CreateRequest body) { //request body is deserialized into CreateRequest record (longUrl, expiresAt)
        UrlMapping m = service.shorten(body.longUrl(), body.expiresAt());
        Map<String, Object> response = new LinkedHashMap<>(); //linked hash map preserves insertion order, useful for JSON responses
        response.put("shortCode", m.getShortCode()); //put the short code in the response
        response.put("shortUrl", baseUrl + m.getShortCode());
        response.put("longUrl", m.getLongUrl());
        response.put("expiresAt", m.getExpiresAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(response); //return 201 Created with the response body containing the short code, short URL, long URL, and expiration date
    }

    // ------------------------------------------------------------------
    // Read (hot path)
    // ------------------------------------------------------------------
    @GetMapping("/{shortCode:[A-Za-z0-9]{1,16}}") //maps GET requests to /{shortCode} to this method, with a regex constraint on shortCode
    public ResponseEntity<Void> redirect(@PathVariable String shortCode,
                                         HttpServletRequest request) { //request is injected to get client IP, user agent, and referer
        Optional<String> target = service.resolve(shortCode);
        if (target.isEmpty()) {
            // 410 Gone signals "was valid, now expired" per HTTP semantics.
            return ResponseEntity.status(HttpStatus.GONE).build();
        }

        // Publish BEFORE returning. Listener is @Async — this is O(µs) enqueue.
        publisher.publishEvent(new UrlAccessedEvent(
                this,
                shortCode,
                clientIp(request),
                request.getHeader(HttpHeaders.USER_AGENT),
                request.getHeader(HttpHeaders.REFERER),
                LocalDateTime.now()
        ));

        HttpHeaders headers = new HttpHeaders();
        headers.setLocation(URI.create(target.get()));
        // 302 Found — non-cacheable redirect; browsers re-hit us for stats.
        // Use 301 only if long-term permanence is intended.
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }

    private static String clientIp(HttpServletRequest req) { //get client IP address, considering X-Forwarded-For header for proxied requests
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            int comma = xff.indexOf(',');
            return (comma > 0 ? xff.substring(0, comma) : xff).trim();
        }
        return req.getRemoteAddr();
    }

    public record CreateRequest(String longUrl, LocalDateTime expiresAt) {}
}
