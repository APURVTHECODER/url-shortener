package com.fintech.urls.service;

import com.fintech.urls.entity.UrlMapping;
import com.fintech.urls.repository.UrlMappingRepository;
import com.fintech.urls.util.Base62Encoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Read-through cached URL lookup + shortening service.
 *
 * <p>Redirect path:
 * <pre>
 *   Redis GET url:{code}
 *      HIT  -> validate expiration -> return longUrl
 *      MISS -> acquire SETNX stampede lock -> query MySQL
 *                   found + valid   -> populate Redis (24h TTL)
 *                   expired/missing -> DEL cache, return empty
 * </pre>
 */
@Slf4j //adds a logger field to the class
@Service //marks this class as a Spring service component, making it eligible for component scanning and dependency injection
@RequiredArgsConstructor //generates a constructor for final fields (repo, redis, encoder)
public class UrlShortenerService {

    public static final String CACHE_PREFIX = "url:"; //prefix for Redis cache keys for URL mappings
    public static final String LOCK_PREFIX  = "lock:url:"; //prefix for Redis lock keys to prevent cache stampedes

    private final UrlMappingRepository repo; //repository for CRUD operations on UrlMapping entities
    private final RedisTemplate<String, Object> redis; //Redis template for interacting with Redis cache
    private final Base62Encoder encoder; //encoder for converting numeric IDs to Base62 short codes

    @Value("${app.cache.ttl-hours:24}") //read from application.properties (or env var) the TTL for cache entries, defaulting to 24 hours
    private long cacheTtlHours;

    @Value("${app.cache.stampede-lock-seconds:5}") //read from application.properties (or env var) the duration for which a stampede lock is held, defaulting to 5 seconds
    private long stampedeLockSeconds;

    // ---------------------------------------------------------------------
    // Write path
    // ---------------------------------------------------------------------

    /**
     * Persists the row first to obtain the auto-increment ID, then encodes
     * that ID via Base62 and updates the row. Executed in a single TX so a
     * crash never leaves a row without a shortCode.
     */
    @Transactional // atomic operation: either both the insert and update succeed, or neither does
    public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
        UrlMapping row = UrlMapping.builder() //build a new UrlMapping entity with the provided longUrl and expiresAt
                .longUrl(longUrl)
                .expiresAt(expiresAt)
                .clickCount(0L)
                .shortCode("__pending__")
                .build();
        row = repo.saveAndFlush(row); //persist the entity to the database and flush changes to obtain the generated ID
        row.setShortCode(encoder.encode(row.getId())); //encode the generated ID to a Base62 short code and set it on the entity
        return repo.save(row);
    }

    //java 7 version below
    // public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    // UrlMapping row = new UrlMapping();
    // row.setLongUrl(longUrl);
    // row.setExpiresAt(expiresAt);
    // row.setClickCount(0L);
    // row.setShortCode("__pending__");

    // row = repo.saveAndFlush(row);

    // String shortCode = encoder.encode(row.getId());
    // row.setShortCode(shortCode);

    // return repo.save(row);
    // }

    // ---------------------------------------------------------------------
    // Read path (hot)
    // ---------------------------------------------------------------------

    /**
     * @return longUrl if code exists and is not expired, {@link Optional#empty()} otherwise.
     */
    public Optional<String> resolve(String shortCode) {
        String cacheKey = CACHE_PREFIX + shortCode;

        // 1. Cache lookup
        Object cached = redis.opsForValue().get(cacheKey); // attempt to retrieve the cached URL mapping from Redis using the cache key
        if (cached instanceof CachedUrl c) {
            if (isExpired(c.getExpiresAt())) {
                redis.delete(cacheKey);
                return Optional.empty();
            }
            return Optional.of(c.getLongUrl());
        }

        // 2. Cache miss -> stampede-safe DB fallback
        return loadFromDbWithStampedeLock(shortCode, cacheKey);
    }

    /**
     * Cache-stampede (thundering herd) protection using Redis {@code SETNX}.
     *
     * <p>The first thread to observe a miss wins the lock and refreshes the
     * cache. Concurrent losers spin briefly and re-check Redis, avoiding
     * a stampede of duplicate MySQL queries against a hot key.
     */
    private Optional<String> loadFromDbWithStampedeLock(String shortCode, String cacheKey) {
        String lockKey = LOCK_PREFIX + shortCode;
        Boolean acquired = redis.opsForValue()
                .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds)); //attempt to acquire a lock in Redis to prevent multiple threads from querying the database simultaneously for the same short code

        if (Boolean.FALSE.equals(acquired)) {
            // Someone else is refreshing — short spin, then re-read cache.
            for (int i = 0; i < 20; i++) {
                try { Thread.sleep(25); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return Optional.empty();
                }
                Object c = redis.opsForValue().get(cacheKey);
                if (c instanceof CachedUrl cu && !isExpired(cu.getExpiresAt())) {
                    return Optional.of(cu.getLongUrl());
                }
            }
            // Fallthrough — go to DB anyway. Correctness > latency here.
        }

        try { // acquired lock, or spin failed — query DB and refresh cache
            Optional<UrlMapping> found = repo.findByShortCode(shortCode);
            if (found.isEmpty()) { // short code not found in the database, delete any stale cache entry and return empty
                redis.delete(cacheKey);
                return Optional.empty();
            }
            UrlMapping m = found.get();
            if (isExpired(m.getExpiresAt())) { // short code found but expired, delete any stale cache entry and return empty
                redis.delete(cacheKey);
                return Optional.empty();
            }
            CachedUrl payload = new CachedUrl(m.getLongUrl(), m.getExpiresAt());
            redis.opsForValue().set(cacheKey, payload, cacheTtlHours, TimeUnit.HOURS);
            return Optional.of(m.getLongUrl());
        } finally { // release the lock if it was acquired, ensuring that other threads can proceed to query the database or refresh the cache
            if (Boolean.TRUE.equals(acquired)) {
                redis.delete(lockKey);
            }
        }
    }

    private static boolean isExpired(LocalDateTime expiresAt) {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }
}
