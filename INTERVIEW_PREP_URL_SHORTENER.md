# URL Shortener Service – Interview Prep Guide

This guide is meant to help you explain the project confidently in interviews from three angles:
- HLD (High-Level Design)
- LLD (Low-Level Design)
- Spring Boot backend fundamentals

The goal is not just to say “I built it”, but to say:
- what problem it solves,
- how the system is structured,
- why each component exists,
- and how the core logic works.

---

## 1. Project Overview

This project is a URL shortener backend service.

It does three main things:
1. Create a short URL from a long URL
2. Resolve a short code back to the original URL
3. Record analytics for redirects

### Core flow
- Client sends a long URL
- Backend saves it in MySQL
- Backend generates a short code
- Later, the short code is used to redirect to the original URL
- Redirect analytics are recorded asynchronously

---

## 2. High-Level Design (HLD)

### Problem statement
We need:
- a fast URL redirect system,
- low-latency reads,
- high availability,
- and safe handling of concurrent traffic.

### Main components
- Client / Frontend
- Spring Boot backend
- MySQL for persistence
- Redis for caching
- Async worker pool for analytics

### Why this design?
- Read-heavy path should be fast
- MySQL is used as source of truth
- Redis reduces database load
- Async processing keeps the redirect response fast

### HLD view
- Request comes into controller
- Business logic is executed in service layer
- Read path checks Redis first
- DB is used as fallback
- Analytics work is deferred to async executor

### Interview-friendly summary
“I designed this as a layered backend system where the hot redirect path is optimized using Redis caching, while MySQL remains the source of truth and analytics work is offloaded asynchronously.”

---

## 3. Low-Level Design (LLD)

### Layered design
The project follows a clean layered structure:

- Controller layer
- Service layer
- Repository layer
- Entity layer
- Config layer

### Why this is good LLD
- Separation of concerns
- Easy to test
- Easy to scale
- Easy to debug

### Main classes

- Controller: [url-shortener-service/src/main/java/com/fintech/urls/controller/UrlRedirectController.java](url-shortener-service/src/main/java/com/fintech/urls/controller/UrlRedirectController.java)
- Service: [url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java](url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java)
- Repository: [url-shortener-service/src/main/java/com/fintech/urls/repository/UrlMappingRepository.java](url-shortener-service/src/main/java/com/fintech/urls/repository/UrlMappingRepository.java)
- Entity: [url-shortener-service/src/main/java/com/fintech/urls/entity/UrlMapping.java](url-shortener-service/src/main/java/com/fintech/urls/entity/UrlMapping.java)
- Redis config: [url-shortener-service/src/main/java/com/fintech/urls/config/RedisConfig.java](url-shortener-service/src/main/java/com/fintech/urls/config/RedisConfig.java)
- Async config: [url-shortener-service/src/main/java/com/fintech/urls/config/AsyncConfig.java](url-shortener-service/src/main/java/com/fintech/urls/config/AsyncConfig.java)

---

## 4. Core Flow in Code

### A. Shorten flow

File: [url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java](url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java)

```java
@Transactional
public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    UrlMapping row = UrlMapping.builder()
            .longUrl(longUrl)
            .expiresAt(expiresAt)
            .clickCount(0L)
            .shortCode("__pending__")
            .build();

    row = repo.saveAndFlush(row);

    row.setShortCode(encoder.encode(row.getId()));
    return repo.save(row);
}
```

### What is happening?
1. Create a new URL mapping object
2. Save it to DB first to get an auto-generated ID
3. Convert the DB ID to a short code using Base62
4. Update the row with the short code
5. Save again

### Why this logic?
Because the short code is derived from the database ID.

### Interview answer
“I first persist the row to obtain the auto-generated ID, then generate the short code from it and update the row. This ensures the mapping is deterministic and consistent.”

---

## 5. Resolve flow

```java
public Optional<String> resolve(String shortCode) {
    String cacheKey = CACHE_PREFIX + shortCode;

    Object cached = redis.opsForValue().get(cacheKey);
    if (cached instanceof CachedUrl c) {
        if (isExpired(c.getExpiresAt())) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        return Optional.of(c.getLongUrl());
    }

    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

### What happens?
- Try Redis first
- If value exists and is valid, return it
- If not, go to MySQL

### Why this is good
- Fast reads
- Reduced DB load
- Better latency

---

## 6. Redis Cache and Why It Exists

### Why Redis?
Because redirect reads are hot.

If every request hits MySQL, the DB becomes the bottleneck.

### What is cached?
The service stores a lightweight object:
- long URL
- expiration time

### Why not cache the full entity?
Because the full entity is heavier and contains more data than needed.

---

## 7. DTO / Cache Payload

File: [url-shortener-service/src/main/java/com/fintech/urls/service/CachedUrl.java](url-shortener-service/src/main/java/com/fintech/urls/service/CachedUrl.java)

```java
public class CachedUrl implements Serializable {
    private String longUrl;
    private LocalDateTime expiresAt;
}
```

### Why this class exists
It is a lightweight cache payload for Redis.

It stores only:
- the long URL
- the expiration date

### Why this is useful
- smaller cache payload
- easier serialization
- no need to touch MySQL to validate expiry

### Interview answer
“I used a lightweight DTO for the Redis cache because the cache only needs the long URL and expiration metadata. That keeps the cached object compact and avoids storing unnecessary data.”

---

## 8. Expiration Logic

```java
private static boolean isExpired(LocalDateTime expiresAt) {
    return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
}
```

### Why this matters
A cached URL should not be served forever.

### Interview answer
“I validate expiration before serving cache entries so stale values are not returned.”

---

## 9. Cache Stampede Protection

File: [url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java](url-shortener-service/src/main/java/com/fintech/urls/service/UrlShortenerService.java)

```java
Boolean acquired = redis.opsForValue()
        .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds));
```

### Problem
If many threads request the same missing short code at once, they all hit MySQL.

### Solution
Use a Redis lock:
- first thread acquires the lock
- it refreshes the cache
- other threads wait briefly and retry

### Why this matters
- avoids DB thundering herd
- improves under load

### Interview answer
“I used a Redis-based lock to prevent the cache-miss storm problem. Only one thread refreshes the cache entry while the others wait and retry.”

---

## 10. Async Processing and Thread Pool

File: [url-shortener-service/src/main/java/com/fintech/urls/config/AsyncConfig.java](url-shortener-service/src/main/java/com/fintech/urls/config/AsyncConfig.java)

```java
@Bean(name = ANALYTICS_EXECUTOR)
public Executor analyticsExecutor() {
    ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
    exec.setCorePoolSize(10);
    exec.setMaxPoolSize(50);
    exec.setQueueCapacity(500);
    exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
    return exec;
}
```

### What it does
Creates a dedicated worker pool for background analytics tasks.

### Why it matters
The main redirect request should stay fast.

### Interview answer
“I offload analytics work to a dedicated async executor so the hot redirect path is not blocked by logging and click-tracking work.”

---

## 11. Back Pressure

```java
exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
```

### What this means
If the pool is overloaded, the caller thread runs the task instead of silently dropping it.

### Why good
- graceful degradation
- system stays stable under load

### Interview answer
“I used a back-pressure strategy so that when the async pool is saturated, work is handled by the caller thread instead of being lost silently.”

---

## 12. Event-Driven Analytics

Files:
- [url-shortener-service/src/main/java/com/fintech/urls/controller/UrlRedirectController.java](url-shortener-service/src/main/java/com/fintech/urls/controller/UrlRedirectController.java)
- [url-shortener-service/src/main/java/com/fintech/urls/event/AnalyticsEventListener.java](url-shortener-service/src/main/java/com/fintech/urls/event/AnalyticsEventListener.java)

```java
publisher.publishEvent(new UrlAccessedEvent(...));

@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) { ... }
```

### Why this is good
- decouples main flow from analytics
- easy to extend
- keeps redirect path simple

---

## 13. Spring Boot Concepts You Must Know

### @SpringBootApplication
Starts the Spring Boot application and enables auto-configuration.

### @RestController
Used for REST endpoints. It returns JSON/data directly.

### @Service
Marks a service layer bean.

### @Repository
Marks a persistence layer bean.

### @Configuration
Used for custom bean setup.

### @Bean
Creates a bean manually.

### @Transactional
Makes a method run in transaction.

### @Async
Runs a method asynchronously.

### @EnableAsync
Enables async support.

### @Value
Reads configuration values from properties/yaml.

### Constructor injection
Preferred over field injection.

Example:
```java
@RequiredArgsConstructor
public class UrlShortenerService {
    private final UrlMappingRepository repo;
    private final RedisTemplate<String, Object> redis;
    private final Base62Encoder encoder;
}
```

### Interview answer
“I prefer constructor injection because it makes dependencies explicit and improves testability.”

---

## 14. JPA / Entity Design

File: [url-shortener-service/src/main/java/com/fintech/urls/entity/UrlMapping.java](url-shortener-service/src/main/java/com/fintech/urls/entity/UrlMapping.java)

```java
@Entity
@Table(
    name = "url_mapping",
    uniqueConstraints = @UniqueConstraint(name = "uk_short_code", columnNames = "short_code"),
    indexes = {
        @Index(name = "idx_short_code", columnList = "short_code"),
        @Index(name = "idx_expires_at", columnList = "expires_at")
    }
)
```

### Why this matters
- entity is mapped to DB
- unique constraint prevents duplicate short codes
- indexes improve lookup speed

### Interview answer
“I designed the entity with database constraints and indexes to support fast lookup and correctness.”

---

## 15. Base62 Encoding

File: [url-shortener-service/src/main/java/com/fintech/urls/util/Base62Encoder.java](url-shortener-service/src/main/java/com/fintech/urls/util/Base62Encoder.java)

```java
private static final String ALPHABET =
        "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
```

### What it does
Converts the numeric database ID into a compact short code.

### Why Base62?
- URL-safe
- compact
- deterministic

### Interview answer
“I use Base62 encoding to convert the DB-generated numeric ID into a compact short URL code that is safe and human-friendly.”

---

## 16. Concurrency and Thread Safety

### Problem
Multiple users can access the same short URL at the same time.

### What protects the system?
- Redis lock for cache miss handling
- Atomic DB update for click count
- Stateless service design
- No shared mutable state in the service

### Example from repository
File: [url-shortener-service/src/main/java/com/fintech/urls/repository/UrlMappingRepository.java](url-shortener-service/src/main/java/com/fintech/urls/repository/UrlMappingRepository.java)

```java
@Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
int incrementClickCount(@Param("code") String shortCode);
```

### Why this is good
It avoids race conditions from read-modify-write logic.

### Interview answer
“I handle concurrency at the right layer: Redis locks for cache coordination and atomic DB updates for correctness.”

---

## 17. Transaction Design

```java
@Transactional
public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    ...
}
```

### Why this matters
The insert and subsequent update should behave like one logical operation.

### Interview answer
“I use transactions for the create flow so the write is atomic and the data does not end up in a partial state.”

---

## 18. What Would You Improve Next?

If the traffic grows, I would consider:
- Redis cluster / replication
- partitioning of analytics data
- queue-based background processing instead of thread pool only
- rate limiting
- read replicas
- CDN-like URL redirection layer

### Interview answer
“If traffic grows, I would scale by sharding analytics, using more distributed cache capacity, and possibly moving background work to a queue-based system.”

---

## 19. Strong Interview Answer Template

You can answer like this:

“I implemented a layered Spring Boot URL shortener service where the controller handles HTTP requests, the service contains business logic, and the repository abstracts MySQL persistence. I use Redis as a read-through cache for hot lookups, `@Transactional` for write consistency, and `@Async` with a dedicated thread pool for analytics so the redirect path stays fast. I also use Redis locks to prevent cache stampede and atomic updates to handle concurrent click counting safely.”

---

## 20. 60-Second Story You Can Say

“Imagine a user enters a long URL. The backend creates a record, saves it to MySQL to get an ID, generates a short Base62 code from that ID, and stores the mapping. On redirect, the system checks Redis first for fast lookup. If the cache misses, it uses a Redis lock to avoid a stampede and then falls back to MySQL. Analytics are processed asynchronously so the user-facing redirect remains fast. That’s the core design of the project.”

---

## 21. Common Interview Questions and How to Answer

### Q1. Why use Redis?
Because redirects are read-heavy and Redis gives low-latency access.

### Q2. Why not just use MySQL for everything?
MySQL is the source of truth, but Redis is faster for hot reads and reduces DB pressure.

### Q3. Why use async processing?
To keep the redirect request path fast and responsive.

### Q4. Why use Base62?
Because it creates compact, URL-safe, human-friendly short codes.

### Q5. Why use a lock in Redis?
To prevent multiple threads from refreshing the same cache entry at once.

### Q6. Why use constructor injection?
It makes dependencies explicit and improves testability.

### Q7. Why use transactions?
To ensure database writes remain consistent.

### Q8. Why use indexes?
To make lookup on short code and expiration efficient.

---

## 22. Final Mental Model

Think of the system like this:

- Controller = front desk
- Service = decision maker
- Repository = database access layer
- Redis = fast memory cache
- Async pool = background workers
- MySQL = durable storage

That is the easiest way to explain the whole project naturally in an interview.

---

## 23. What to Memorize Before the Interview

Memorize these 8 points:
1. What the system does
2. Why Redis is used
3. Why async is used
4. Why Base62 is used
5. Why transactions are used
6. Why constructor injection is used
7. Why Redis lock is used
8. Why indexes/constraints matter

---

## 24. Quick Revision Checklist

Before the interview, be ready to explain:
- the problem statement
- the architecture layers
- the short URL creation flow
- the redirect flow
- the Redis caching strategy
- the async analytics design
- the concurrency protection strategy
- the database and indexing choices
- why this design is scalable and maintainable
