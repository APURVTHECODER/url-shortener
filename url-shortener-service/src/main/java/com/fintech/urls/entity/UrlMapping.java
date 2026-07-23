package com.fintech.urls.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Core URL mapping entity.
 *
 * <p>Explicit B-Tree indexes are declared for:
 * <ul>
 *   <li>{@code shortCode} — O(log N) point-lookup on the hot redirect path.</li>
 *   <li>{@code expiresAt} — enables efficient range scans for TTL sweepers /
 *       expiration filtering without full table scans.</li>
 * </ul>
 */
@Entity //marks this class as a JPA entity, mapping it to a database table
@Table(
        name = "url_mapping",
        uniqueConstraints = @UniqueConstraint(name = "uk_short_code", columnNames = "short_code"),
        indexes = {
                @Index(name = "idx_short_code", columnList = "short_code"),
                @Index(name = "idx_expires_at", columnList = "expires_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UrlMapping {

    /** Auto-increment surrogate key — feeds the Base62 encoder. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Base62-encoded public short code. Unique + indexed for O(log N) lookup. */
    @Column(name = "short_code", nullable = false, length = 16, unique = true)
    private String shortCode;

    /** Destination long URL. TEXT-sized because URLs can exceed 255 chars. */
    @Column(name = "long_url", nullable = false, columnDefinition = "TEXT")
    private String longUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Nullable => "never expires". Indexed for time-range sweeps. */
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    /**
     * Best-effort denormalized counter. Precise per-hit stats are computed
     * from {@link AnalyticsLog}; this counter accelerates dashboards.
     */
    @Column(name = "click_count", nullable = false)
    private Long clickCount;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (clickCount == null) clickCount = 0L;
    }
}
