package com.fintech.urls.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.time.LocalDateTime;

/**
 * Immutable domain event fired the moment a redirect is served.
 * Carries all request metadata needed for downstream analytics persistence.
 */
@Getter
public class UrlAccessedEvent extends ApplicationEvent {

    private final String shortCode;
    private final String ipAddress;
    private final String userAgent;
    private final String referer;
    private final LocalDateTime accessedAt;

    public UrlAccessedEvent(Object source,
                            String shortCode,
                            String ipAddress,
                            String userAgent,
                            String referer,
                            LocalDateTime accessedAt) {
        super(source);
        this.shortCode = shortCode;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.referer = referer;
        this.accessedAt = accessedAt;
    }
}
