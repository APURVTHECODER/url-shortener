package com.fintech.urls.service;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Compact DTO cached in Redis so we can enforce expiration without touching MySQL.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CachedUrl implements Serializable {
    private String longUrl;
    private LocalDateTime expiresAt; // null => never expires
}
