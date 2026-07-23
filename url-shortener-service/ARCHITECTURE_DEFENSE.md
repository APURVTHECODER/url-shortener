# ARCHITECTURE_DEFENSE.md — High-Throughput URL Mapping & Analytics Service

> Interview Defense Guide. Written to be read top-to-bottom the night before a
> system-design round. Every design decision below is deliberate; every
> alternative is explicitly rejected with a reason.

---

## 1. System Data Flow (ASCII)

```
                       ┌────────────────────────┐
   HTTP GET /{code} ─▶ │ UrlRedirectController  │
                       │  (Tomcat NIO thread)   │
                       └───────────┬────────────┘
                                   │ service.resolve(code)
                                   ▼
                       ┌────────────────────────┐
                       │  UrlShortenerService   │
                       │  READ-THROUGH CACHE    │
                       └───────────┬────────────┘
                                   │
                 ┌─────────────────┴──────────────────┐
                 │                                    │
        (1) Redis GET url:{code}                      │
                 │                                    │
        ┌────────┴────────┐                           │
        │ HIT  → longUrl  │  (sub-ms)                 │
        │ MISS ↓          │                           │
        └────────┬────────┘                           │
                 │                                    │
        (2) SETNX lock:url:{code} (5s TTL)  ◀── stampede guard
                 │                                    │
        (3) MySQL SELECT ... WHERE short_code = ?     │
                 │   (B-Tree idx_short_code, O(log N))│
                 ▼                                    │
        (4) if valid → SET url:{code} EX 86400        │
                 │                                    │
                 ▼                                    │
        (5) return longUrl ────────────────────────────┘
                                   │
   HTTP 302 Location: longUrl ◀────┤   (returned NOW)
                                   │
                                   │ publisher.publishEvent(UrlAccessedEvent)
                                   ▼
                    ┌─────────────────────────────┐
                    │ Spring ApplicationEvent Bus │
                    └──────────────┬──────────────┘
                                   │ @Async(analyticsExecutor)
                                   ▼
                    ┌─────────────────────────────┐
                    │  ThreadPoolTaskExecutor     │
                    │  core=10 max=50 queue=500   │
                    │  reject=CallerRunsPolicy    │
                    └──────────────┬──────────────┘
                                   ▼
                    ┌─────────────────────────────┐
                    │  AnalyticsEventListener     │
                    │  INSERT analytics_log       │
                    │  UPDATE click_count += 1    │
                    └─────────────────────────────┘
```

---

## 2. Line-by-Line Annotation Walkthrough

### `@Async` (`AnalyticsEventListener`)
Spring wraps the bean in a CGLIB proxy. Calls into the annotated method are
intercepted and re-dispatched to the executor named in the annotation
(`AsyncConfig.ANALYTICS_EXECUTOR`). Because the redirect thread returns as
soon as `publishEvent()` enqueues, the client sees a 302 with zero
telemetry-related latency.

### `@EventListener`
Lightweight successor to `implements ApplicationListener<UrlAccessedEvent>`.
Spring auto-registers it during context refresh; the payload type is inferred
from the method signature. Combined with `@Async`, event handling becomes a
fire-and-forget message bus without pulling in Kafka/RabbitMQ.

### `ThreadPoolTaskExecutor`
Wraps `java.util.concurrent.ThreadPoolExecutor`. Semantics:
1. Submit → if `activeThreads < core` → spawn a new core thread.
2. Else → offer to the bounded queue (500).
3. Else → spawn threads up to `max` (50).
4. Else → `RejectedExecutionHandler` fires. We chose `CallerRunsPolicy`:
   the HTTP thread runs the analytics insert itself, providing organic
   back-pressure instead of silent drops.

### `@Index` (on `UrlMapping`)
Emits `CREATE INDEX idx_short_code ON url_mapping(short_code)` at schema
generation. InnoDB indexes are B+Trees; point-lookup is O(log N) with
typical fanout ~100 giving ~4 IO hops for a billion rows. `idx_expires_at`
lets a cleanup job do `WHERE expires_at < NOW()` as a range scan rather
than a full table scan.

### `RedisTemplate<String, Object>`
Configured with `StringRedisSerializer` for keys (human-inspectable via
`redis-cli`) and `GenericJackson2JsonRedisSerializer` for values so we can
persist the `CachedUrl` DTO with type metadata — enabling expiration checks
without a DB roundtrip.

### `@Transactional`
Applied to both `shorten()` and the async listener. The listener runs in a
NEW transaction on the analytics thread (a separate thread cannot inherit
the HTTP request's TX context — this is correct and desired).

### HTTP 302 vs 301
`302 Found` = temporary redirect, not cached by intermediaries by default.
This is deliberate: caching a 301 would let the browser skip our service on
subsequent visits, destroying analytics fidelity. Use `301` only when
permanence + SEO signal is worth losing per-hit telemetry.

---

## 3. Deep-Dive Trade-Offs & Interview Q&A

### Q1. How does this service achieve sub-millisecond read latency?

Hot path is served entirely from Redis:

```
Redis roundtrip on localhost:   ~0.1–0.3 ms
JSON deserialize CachedUrl:     ~0.05 ms
Servlet write of 302 headers:   ~0.1 ms
```

MySQL is never touched on a warm cache. TTL = 24h ensures very high hit
ratios for realistic URL popularity distributions (Zipfian — top 1% of
codes drive >90% of traffic). Analytics is decoupled onto a different
thread pool so p99 read latency is bounded by Redis+Tomcat, not by an
insert into `analytics_log`.

### Q2. How do you prevent cache stampedes when a hot URL expires?

The classic *thundering herd*: TTL flip on a viral short code lets N
concurrent requests all see a MISS and stampede MySQL simultaneously.

Mitigation used here — **single-flight via `SETNX`**:

```
SET lock:url:{code} 1 NX EX 5   # only one winner
```

The winner refreshes the cache from MySQL. Losers spin (25 ms × up to
20 tries = 500 ms budget) and re-read Redis. Only one DB query per hot
key per TTL boundary. The lock has its own TTL so a crashed winner
cannot deadlock the key.

Alternatives considered and rejected for this scope:
* **Probabilistic early recomputation (XFetch)** — great but harder to
  reason about in a code review.
* **Redisson RLock / Redlock** — additional dependency; SETNX with a TTL
  suffices for cache regeneration (correctness of cache is not required).

### Q3. What happens if the async queue fills up during a traffic spike?

Flow:
1. `activeThreads == max (50)` AND `queue.size() == 500`.
2. `RejectedExecutionHandler.rejectedExecution()` fires.
3. We configured `CallerRunsPolicy`: **the Tomcat HTTP thread executes
   the analytics insert inline**.

Consequences:
* Redirects still succeed — no user-visible failure.
* HTTP threads slow down under sustained overload, which naturally
  throttles the ingress rate (organic back-pressure) rather than
  silently dropping analytics.
* Alternative `DiscardOldestPolicy` or `AbortPolicy` would trade
  analytics fidelity for redirect latency; unacceptable for a fintech
  audit trail.

If we ever need durability guarantees, the event listener should publish
to Kafka instead of writing MySQL directly; queue pressure then becomes
Kafka producer buffer pressure, which is bounded by the broker.

### Q4. Why Base62 over MD5/SHA256 or Random UUIDs?

| Property | Base62(auto-inc ID) | MD5/SHA256 truncated | UUIDv4 |
|---|---|---|---|
| Deterministic mapping | ✅ | ❌ (collisions ↑ as truncation ↑) | ✅ |
| Short (7–8 chars for 10¹³ URLs) | ✅ | ❌ (need ≥10 to avoid collisions) | ❌ (22+) |
| Collision handling loop | none | required | none |
| Sequential = index locality | ✅ | ❌ (random inserts split pages) | ❌ |
| URL-safe alphabet | ✅ | ✅ | ✅ (with dashes) |
| Reversible for debugging | ✅ | ❌ | ❌ |

Auto-inc + Base62 is a 1-to-1 function so the write path never needs a
"generate, check collision, retry" loop — critical for insert throughput
under concurrent load.

The only trade-off is enumerability (a user can guess `abc → abd`). For
public link shorteners this is fine; if you need unguessable codes,
XOR the auto-inc ID with a secret pre-encoding, or interleave with a
random suffix — the encoder stays unchanged.

### Q5. How is the B-Tree index on `shortCode` mathematically justified?

InnoDB stores secondary indexes as B+Trees. For a tree of `N` rows with
fanout `b`:

```
depth  = ⌈ log_b (N) ⌉
IOPS   = depth   (each level = 1 page read; leaf pages ~16 KB)
```

For `N = 10⁹` rows and typical `b ≈ 100`:

```
depth = ⌈ log₁₀₀ (10⁹) ⌉ = ⌈ 9 / 2 ⌉ = 5 hops
```

Upper levels are almost always in the buffer pool, so realistic disk IO
is 1–2 pages per lookup — sub-millisecond on NVMe, and irrelevant here
because Redis intercepts 99%+ of traffic.

A hash index (e.g. MEMORY engine or InnoDB adaptive hash) offers O(1)
point-lookup but no range scans — we deliberately want range semantics
on `expires_at` for the cleanup sweeper. B-Tree wins on the composite
requirement.

---

## Appendix — Operational Notes

* **Cleanup sweeper**: a `@Scheduled` cron every hour issues
  `DELETE FROM url_mapping WHERE expires_at < NOW() LIMIT 10000`
  — bounded batch to keep replication lag low.
* **Metrics to expose via Micrometer**: `cache.hit.ratio`,
  `analytics.queue.depth`, `redirect.latency.p99`,
  `stampede.lock.contentions`.
* **Failure modes**:
  * Redis down → service degrades to direct MySQL reads; latency ↑ but
    correctness preserved. Add a circuit breaker on Redis calls to
    avoid amplifying failures.
  * MySQL primary down → writes fail; reads still served from Redis for
    up to 24 h (TTL). This is a graceful degradation, not an outage.
