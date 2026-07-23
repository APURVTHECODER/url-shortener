package com.fintech.urls.event;

import com.fintech.urls.config.AsyncConfig;
import com.fintech.urls.entity.AnalyticsLog;
import com.fintech.urls.repository.AnalyticsLogRepository;
import com.fintech.urls.repository.UrlMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs on the {@code analyticsExecutor} thread pool — completely decoupled
 * from the HTTP thread that served the 302 redirect.
 *
 * <p>The {@code @Async} annotation causes Spring to submit the invocation to
 * the named executor. {@code @EventListener} is a lightweight alternative to
 * {@code @ApplicationListener<T>} that avoids the raw-type gymnastics.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsEventListener {

    private final AnalyticsLogRepository analyticsLogRepository;
    private final UrlMappingRepository urlMappingRepository;

    @Async(AsyncConfig.ANALYTICS_EXECUTOR)
    @EventListener
    @Transactional
    public void onUrlAccessed(UrlAccessedEvent event) {
        try {
            AnalyticsLog logRow = AnalyticsLog.builder()
                    .shortCode(event.getShortCode())
                    .ipAddress(event.getIpAddress())
                    .userAgent(truncate(event.getUserAgent(), 512))
                    .referer(truncate(event.getReferer(), 512))
                    .accessedAt(event.getAccessedAt())
                    .build();
            analyticsLogRepository.save(logRow);

            // Atomic increment; safe under concurrent updates.
            urlMappingRepository.incrementClickCount(event.getShortCode());
        } catch (Exception ex) {
            // Never propagate — analytics MUST NOT break the user redirect.
            log.error("Failed persisting analytics for {}", event.getShortCode(), ex);
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
