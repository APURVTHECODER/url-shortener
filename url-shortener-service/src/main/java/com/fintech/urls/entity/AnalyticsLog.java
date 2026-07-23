package com.fintech.urls.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Append-only click telemetry.
 *
 * <p>Written exclusively by the {@code AnalyticsEventListener} on the async
 * thread pool — never on the redirect HTTP path.
 */
@Entity //marks this class as a JPA entity, mapping it to a database table
@Table(
        name = "analytics_log",
        indexes = {
                @Index(name = "idx_al_short_code", columnList = "short_code"),
                @Index(name = "idx_al_accessed_at", columnList = "accessed_at")
        }
)
@Getter
@Setter
@NoArgsConstructor //generates a no-argument constructor, required by JPA
@AllArgsConstructor
@Builder //generates a builder pattern for creating instances of this class
public class AnalyticsLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "short_code", nullable = false, length = 16)
    private String shortCode;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "referer", length = 512)
    private String referer;

    @Column(name = "accessed_at", nullable = false)
    private LocalDateTime accessedAt;
}
