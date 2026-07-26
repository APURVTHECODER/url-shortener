# URL Shortener Service - Comprehensive Interview Preparation Guide
## For Backend Engineer / SDE 2 Position (2+ YOE)

---

## Table of Contents
1. [Spring Boot Deep Dive](#spring-boot-deep-dive)
2. [High-Level Design (HLD) Questions](#high-level-design-hld-questions)
3. [Low-Level Design (LLD) Questions](#low-level-design-lld-questions)
4. [Algorithms & Data Structures](#algorithms--data-structures)
5. [Annotations Deep Dive](#annotations-deep-dive)
6. [Time Complexity Analysis](#time-complexity-analysis)
7. [Concurrency & Threading](#concurrency--threading)
8. [Database & Caching](#database--caching)
9. [System Design Scenarios](#system-design-scenarios)
10. [Project-Specific Questions](#project-specific-questions)
11. [Behavioral Questions](#behavioral-questions)

---

## Spring Boot Deep Dive

### Q1: Explain the Spring Boot annotations used in this project and their purpose.

**Answer:**

**@SpringBootApplication**
- Combination of three annotations: `@Configuration`, `@EnableAutoConfiguration`, `@ComponentScan`
- Enables auto-configuration of Spring application context
- Scans for components in the package and sub-packages
- Used in `UrlShortenerApplication` main class

**@RestController**
- Specialized version of `@Controller`
- Combines `@Controller` and `@ResponseBody`
- Automatically serializes return objects to JSON
- Used in `UrlRedirectController` for REST endpoints

**@Service**
- Indicates a service-layer component
- Specializes `@Component` for business logic
- Used in `UrlShortenerService` and `AnalyticsEventListener`
- Enables transaction management and AOP

**@Repository**
- Indicates a data access layer component
- Specializes `@Component` for DAO/Repository pattern
- Provides automatic exception translation (JPA exceptions to Spring exceptions)
- Used in `UrlMappingRepository` and `AnalyticsLogRepository`

**@Configuration**
- Indicates a class with bean definitions
- Replaces XML-based configuration
- Used in `RedisConfig` and `AsyncConfig`
- Methods annotated with `@Bean` define beans

**@Bean**
- Defines a bean in Spring container
- Method name becomes bean name by default
- Used to configure `RedisTemplate` and `ThreadPoolTaskExecutor`
- Supports dependency injection via method parameters

**@Autowired vs Constructor Injection**
- We use `@RequiredArgsConstructor` (Lombok) for constructor injection
- Constructor injection is preferred over field injection
- Makes dependencies explicit and immutable
- Easier to test with mocks

**@Transactional**
- Defines transaction boundaries for methods
- Ensures atomicity of database operations
- Used in `shorten()` method and `onUrlAccessed()` method
- Supports rollback on runtime exceptions

**@Async**
- Enables asynchronous method execution
- Method runs on separate thread pool
- Used in `AnalyticsEventListener.onUrlAccessed()`
- Requires `@EnableAsync` at application level

**@EnableAsync**
- Enables Spring's async method execution
- Configured in `UrlShortenerApplication`
- Required for `@Async` methods to work

**@EventListener**
- Registers a method as an event listener
- Alternative to implementing `ApplicationListener`
- Used in `AnalyticsEventListener`
- Supports `@Async` for async event handling

**@Value**
- Injects values from properties files or environment variables
- Used for `app.base-url`, cache TTL, lock duration
- Supports default values with colon syntax

**@CrossOrigin**
- Configures Cross-Origin Resource Sharing (CORS)
- Allows frontend to call backend from different origin
- Used in `UrlRedirectController` for local development

**@Entity**
- Marks a class as JPA entity
- Maps to database table
- Used in `UrlMapping` and `AnalyticsLog`

**@Table**
- Specifies table name and constraints
- Defines indexes and unique constraints
- Used for performance optimization

**@Id**
- Marks primary key field
- Used with `@GeneratedValue` for auto-generation

**@GeneratedValue**
- Specifies primary key generation strategy
- `GenerationType.IDENTITY` uses database auto-increment

**@Column**
- Customizes column mapping
- Specifies name, nullability, length, constraints

**@Index**
- Defines database indexes
- Used for query performance optimization

**@PrePersist**
- Lifecycle callback before entity persistence
- Used to set default values (timestamps, counters)

**@Query**
- Defines custom JPQL query
- Used for atomic click count increment
- Supports `@Param` for parameter binding

**@Modifying**
- Indicates query modifies data (INSERT/UPDATE/DELETE)
- Required for custom modifying queries
- Used with `@Query`

**@Param**
- Binds method parameters to query parameters
- Prevents SQL injection
- Used in custom queries

---

### Q2: How does Spring Boot auto-configuration work in this project?

**Answer:**

Spring Boot auto-configuration works through the following mechanism:

1. **@EnableAutoConfiguration**
   - Part of `@SpringBootApplication`
   - Enables automatic bean creation based on classpath dependencies

2. **Conditional Annotations**
   - `@ConditionalOnClass`: Creates bean if class exists on classpath
   - `@ConditionalOnMissingBean`: Creates bean if no existing bean
   - `@ConditionalOnProperty`: Creates based on property values

3. **In This Project:**
   - **DataSourceAutoConfiguration**: Detects MySQL driver, creates DataSource
   - **JpaRepositoryAutoConfiguration**: Detects Spring Data JPA, creates EntityManager
   - **RedisAutoConfiguration**: Detects Spring Data Redis, creates RedisConnectionFactory
   - **WebMvcAutoConfiguration**: Configures Spring MVC, DispatcherServlet

4. **Custom Configuration**
   - We override auto-configuration via `@Configuration` classes
   - `RedisConfig` customizes Redis serialization
   - `AsyncConfig` customizes thread pool

5. **application.yml/properties**
   - External configuration overrides defaults
   - Database URL, credentials, Redis host

**Interview Tip:** Explain that auto-configuration reduces boilerplate but we customize where needed for specific requirements like custom serializers or thread pool sizing.

---

### Q3: Explain dependency injection patterns used and why constructor injection is preferred.

**Answer:**

**Patterns Used:**

1. **Constructor Injection** (Primary)
   ```java
   @RequiredArgsConstructor
   public class UrlShortenerService {
       private final UrlMappingRepository repo;
       private final RedisTemplate<String, Object> redis;
       private final Base62Encoder encoder;
   }
   ```
   - Lombok generates constructor with all final fields
   - Dependencies are immutable (final)
   - Explicitly declared in constructor

2. **Method Injection** (via @Bean methods)
   ```java
   @Bean
   public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf)
   ```
   - Dependencies injected as method parameters
   - Used in configuration classes

**Why Constructor Injection is Preferred:**

1. **Immutability**
   - Dependencies are final, cannot be reassigned
   - Thread-safe by design
   - Prevents accidental modification

2. **Explicit Dependencies**
   - Constructor signature shows all required dependencies
   - Easy to understand class requirements
   - Fail-fast if dependencies missing

3. **Testability**
   - Easy to inject mocks in unit tests
   - No reflection needed
   - Clear test setup

4. **No Partial Initialization**
   - Object cannot be created without all dependencies
   - Prevents null pointer exceptions
   - Ensures valid state

5. **Final Fields**
   - Enables compiler optimizations
   - Clear intent of required dependencies

**Field Injection (Not Used):**
```java
@Autowired
private UrlMappingRepository repo; // AVOID
```
- Disadvantages:
  - Dependencies can be null
  - Harder to test
  - Hidden dependencies
  - Not immutable

**Setter Injection (Not Used):**
```java
@Autowired
public void setRepo(UrlMappingRepository repo) { // AVOID
    this.repo = repo;
}
```
- Disadvantages:
  - Dependencies can be changed after creation
  - Not immutable
  - Can be called multiple times

---

### Q4: How does Spring transaction management work in this project?

**Answer:**

**@Transactional Annotation:**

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

**Transaction Management Mechanism:**

1. **Proxy Pattern**
   - Spring creates proxy around `@Transactional` methods
   - Proxy manages transaction lifecycle
   - Actual method executes within transaction

2. **Transaction Propagation** (Default: REQUIRED)
   - If no transaction exists, create new one
   - If transaction exists, join existing one
   - All database operations in single transaction

3. **Transaction Boundaries**
   - Transaction starts before method execution
   - Transaction commits after successful completion
   - Transaction rolls back on runtime exception

4. **In This Project:**
   - **shorten()**: Two DB operations (insert + update) must be atomic
   - **onUrlAccessed()**: Analytics insert + click increment must be atomic

5. **Transaction Manager**
   - `JpaTransactionManager` for JPA/Hibernate
   - Configured automatically by Spring Boot
   - Manages JDBC connections

**Why Transactions Matter:**

1. **Atomicity**
   - Either both operations succeed or both fail
   - No partial state in database
   - Prevents orphaned rows with "__pending__" shortCode

2. **Consistency**
   - Database remains in valid state
   - Constraints enforced within transaction

3. **Isolation**
   - Concurrent transactions don't interfere
   - Default isolation: READ_COMMITTED

4. **Durability**
   - Committed changes persist even if system crashes

**Transaction Rollback:**

```java
@Transactional
public UrlMapping shorten(...) {
    // If exception occurs here, both operations roll back
    row = repo.saveAndFlush(row);
    row.setShortCode(encoder.encode(row.getId()));
    return repo.save(row);
}
```

**Interview Tip:** Explain that transactions ensure the two-step process (insert for ID, update for shortCode) never leaves the database in an inconsistent state.

---

### Q5: Explain Spring's event mechanism and how it's used for async analytics.

**Answer:**

**Spring Event Mechanism:**

1. **Event Publishing**
   ```java
   publisher.publishEvent(new UrlAccessedEvent(
       this, shortCode, ipAddress, userAgent, referer, LocalDateTime.now()
   ));
   ```
   - `ApplicationEventPublisher` publishes events
   - Events are synchronous by default
   - All listeners execute in same thread

2. **Event Listening**
   ```java
   @Async(AsyncConfig.ANALYTICS_EXECUTOR)
   @EventListener
   @Transactional
   public void onUrlAccessed(UrlAccessedEvent event) {
       // Async processing
   }
   ```
   - `@EventListener` registers method as listener
   - `@Async` makes it asynchronous
   - Executes on dedicated thread pool

3. **Event Object**
   ```java
   public class UrlAccessedEvent extends ApplicationEvent {
       private final String shortCode;
       private final String ipAddress;
       // ... other fields
   }
   ```
   - Extends `ApplicationEvent`
   - Carries event data
   - Immutable (all fields final)

**Why Event-Driven Architecture:**

1. **Decoupling**
   - Controller doesn't know about analytics logic
   - Easy to add new listeners without changing controller
   - Separation of concerns

2. **Async Processing**
   - Redirect response not blocked by analytics
   - Better user experience
   - Analytics failure doesn't break redirects

3. **Scalability**
   - Multiple listeners can process same event
   - Easy to add new features (email notifications, webhooks)
   - Load distributed across thread pool

4. **Testability**
   - Can test controller without analytics
   - Can test analytics independently
   - Mock event publisher in tests

**Event Flow:**

```
HTTP Request → Controller → Publish Event → Return Response
                                      ↓
                              Thread Pool Queue
                                      ↓
                              Analytics Listener
                                      ↓
                              Database Write
```

**Synchronous vs Async:**

**Synchronous (Default):**
```java
@EventListener  // Runs in same thread
public void onUrlAccessed(UrlAccessedEvent event) {
    // Blocks until complete
}
```

**Asynchronous (Used in Project):**
```java
@Async("analyticsExecutor")  // Runs on thread pool
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // Returns immediately, processes async
}
```

**Interview Tip:** Explain that this pattern is ideal for fire-and-forget operations like analytics, logging, and notifications where immediate processing isn't required.

---

### Q6: How does Spring Data JPA work in this project?

**Answer:**

**Spring Data JPA Mechanism:**

1. **Repository Interfaces**
   ```java
   public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {
       Optional<UrlMapping> findByShortCode(String shortCode);
   }
   ```
   - No implementation required
   - Spring generates proxy at runtime
   - Implements CRUD operations automatically

2. **Query Derivation**
   ```java
   Optional<UrlMapping> findByShortCode(String shortCode);
   ```
   - Method name defines query
   - `findBy` + property name = WHERE clause
   - Spring generates JPQL: `SELECT u FROM UrlMapping u WHERE u.shortCode = :shortCode`

3. **Custom Queries**
   ```java
   @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
   @Modifying
   int incrementClickCount(@Param("code") String shortCode);
   ```
   - Custom JPQL for complex operations
   - `@Param` binds parameters safely
   - `@Modifying` for update/delete queries

4. **Entity Mapping**
   ```java
   @Entity
   @Table(name = "url_mapping")
   public class UrlMapping {
       @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
       private Long id;
   }
   ```
   - JPA annotations map to database
   - Automatic CRUD generation
   - Dirty checking for updates

**How It Works Internally:**

1. **EntityManager**
   - JPA core interface
   - Manages entity lifecycle
   - Handles persistence context

2. **Hibernate Implementation**
   - Default JPA provider in Spring Boot
   - Generates SQL from JPQL
   - Handles caching (first-level cache)

3. **Transaction Integration**
   - EntityManager bound to transaction
   - Flush at commit time
   - Rollback support

**Repository Methods Available:**

**Inherited from JpaRepository:**
- `save()`: Insert or update
- `saveAll()`: Batch insert/update
- `findById()`: Find by primary key
- `findAll()`: Find all entities
- `delete()`: Delete entity
- `count()`: Count entities
- `existsById()`: Check existence

**Custom Methods:**
- `findByShortCode()`: Derived query
- `incrementClickCount()`: Custom update query

**Performance Considerations:**

1. **Lazy Loading**
   - Relationships lazy-loaded by default
   - Avoids unnecessary queries
   - Can cause N+1 problem if not careful

2. **First-Level Cache**
   - Session-scoped cache
   - Automatic within transaction
   - Reduces duplicate queries

3. **Batch Operations**
   - `saveAll()` more efficient than multiple `save()`
   - Reduces round trips

**Interview Tip:** Explain that Spring Data JPA eliminates boilerplate DAO code while providing flexibility for custom queries when needed.

---

### Q7: Explain the thread pool configuration and async execution model.

**Answer:**

**Thread Pool Configuration:**

```java
@Configuration
public class AsyncConfig implements AsyncConfigurer {
    
    @Bean(name = ANALYTICS_EXECUTOR)
    public Executor analyticsExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(10);
        exec.setMaxPoolSize(50);
        exec.setQueueCapacity(500);
        exec.setKeepAliveSeconds(60);
        exec.setThreadNamePrefix("analytics-");
        exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(30);
        exec.initialize();
        return exec;
    }
}
```

**Configuration Parameters Explained:**

1. **Core Pool Size (10)**
   - Number of threads always alive
   - Matches steady-state traffic
   - Avoids thread creation overhead

2. **Max Pool Size (50)**
   - Maximum threads that can be created
   - Handles traffic bursts
   - Prevents unbounded growth

3. **Queue Capacity (500)**
   - Tasks wait in queue when core pool busy
   - Absorbs micro-bursts
   - Balances memory vs. latency

4. **Keep Alive Seconds (60)**
   - Idle threads terminate after 60 seconds
   - Reduces resource usage
   - Threads below core size are kept alive

5. **Thread Name Prefix**
   - "analytics-" prefix for easy debugging
   - Identifies threads in logs
   - Useful for monitoring

6. **Rejected Execution Policy (CallerRunsPolicy)**
   - If queue full, caller thread executes task
   - Back-pressure mechanism
   - Never drops tasks silently

7. **Graceful Shutdown**
   - Wait for tasks to complete on shutdown
   - Max 30 second wait
   - Prevents data loss

**Thread Pool Behavior:**

**Normal Operation:**
```
Task arrives → Core thread available? → Yes → Execute immediately
                                    → No → Queue available? → Yes → Queue
                                                         → No → Create new thread (below max)
```

**Burst Traffic:**
```
Tasks arrive → Core threads busy → Queue fills → New threads created (up to max)
```

**Saturation:**
```
Queue full + Max threads reached → CallerRunsPolicy → HTTP thread executes task
```

**Async Execution Flow:**

```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // This runs on analytics thread pool
    analyticsLogRepository.save(logRow);
    urlMappingRepository.incrementClickCount(event.getShortCode());
}
```

1. **HTTP Thread:**
   - Receives request
   - Publishes event
   - Returns response (302 redirect)
   - ~1-2ms total

2. **Analytics Thread:**
   - Picks up event from queue
   - Executes analytics logic
   - ~10-20ms (non-blocking)

**Why This Design:**

1. **Non-blocking Redirects**
   - User gets fast response
   - Analytics doesn't block main flow

2. **Back-Pressure**
   - CallerRunsPolicy prevents overload
   - System degrades gracefully

3. **Resource Management**
   - Bounded thread pool
   - No unbounded growth
   - Predictable memory usage

**Interview Tip:** Explain that this design prioritizes user-facing latency (redirects) over analytics completeness, with back-pressure to prevent system overload.

---

## High-Level Design (HLD) Questions

### Q8: Explain the high-level architecture of this URL shortener system.

**Answer:**

**Architecture Overview:**

```
┌─────────────┐
│   Client    │
│  (Browser)  │
└──────┬──────┘
       │ HTTP
       ↓
┌─────────────────┐
│  React Frontend │
│  (Vite:5173)    │
└──────┬──────────┘
       │ REST API
       ↓
┌─────────────────────┐
│  Spring Boot Backend│
│      (8088)         │
└──────┬──────────────┘
       │
       ├──────────────┬──────────────┐
       │              │              │
       ↓              ↓              ↓
┌──────────┐  ┌──────────┐  ┌──────────────┐
│  MySQL   │  │  Redis   │  │ Thread Pool  │
│ (3306)   │  │ (6379)   │  │ (Analytics)  │
└──────────┘  └──────────┘  └──────────────┘
```

**Architecture Layers:**

1. **Presentation Layer**
   - React Frontend (TanStack Router, React Query)
   - REST API consumption
   - User interface

2. **API Layer**
   - Spring Boot REST Controller
   - Request validation
   - Response serialization

3. **Business Logic Layer**
   - URL Shortening Service
   - Cache Management
   - Event Publishing

4. **Data Access Layer**
   - JPA Repositories
   - MySQL persistence
   - Redis caching

5. **Infrastructure Layer**
   - MySQL Database
   - Redis Cache
   - Thread Pool

**Key Design Decisions:**

1. **Read-Through Cache**
   - Redis as cache layer
   - MySQL as source of truth
   - Reduces database load

2. **Async Analytics**
   - Event-driven architecture
   - Separate thread pool
   - Non-blocking redirects

3. **Stateless Service**
   - No session state
   - Horizontal scaling ready
   - Load balancer friendly

4. **Base62 Encoding**
   - Deterministic short codes
   - URL-safe characters
   - Compact representation

**Data Flow:**

**Shorten Flow:**
```
Client → Frontend → Backend → MySQL (insert) → Base62 encode → MySQL (update) → Response
```

**Redirect Flow:**
```
Client → Backend → Redis (check) → Cache hit? → Yes: Return URL
                                         → No: MySQL query → Redis populate → Return URL
                              → Publish event → Async analytics
```

**Scalability Characteristics:**

1. **Read Scaling**
   - Redis cache reduces DB load
   - Read replicas possible
   - CDN for redirects

2. **Write Scaling**
   - MySQL sharding by short code
   - Async analytics offload
   - Message queue for events

3. **Horizontal Scaling**
   - Stateless backend
   - Load balancer
   - Multiple instances

**Interview Tip:** Emphasize the separation of hot path (redirects) from cold path (analytics), and how caching optimizes the read-heavy workload.

---

### Q9: Why did you choose Redis for caching instead of other solutions?

**Answer:**

**Redis vs Alternatives:**

**1. Redis vs Memcached:**

| Feature | Redis | Memcached |
|---------|-------|-----------|
| Data Types | Strings, Lists, Sets, Hashes, etc. | Strings only |
| Persistence | RDB/AOF snapshots | In-memory only |
| Replication | Built-in | No native support |
| Clustering | Built-in | External |
| Memory Management | LRU, LFU, TTL | LRU only |
| Complexity | Higher | Simpler |

**Choice: Redis because:**
- Need persistence (cache survives restart)
- Need data structures (for future features)
- Need replication (high availability)
- Need TTL support (expiration)

**2. Redis vs Application-Level Cache (Caffeine/Guava):**

| Feature | Redis | Caffeine/Guava |
|---------|-------|----------------|
| Scope | Distributed | Local JVM |
| Scalability | Shared across instances | Per-instance |
| Consistency | Eventual | Immediate |
| Network Latency | Yes | No |
| Use Case | Multi-instance | Single-instance |

**Choice: Redis because:**
- Plan for horizontal scaling
- Need shared cache across instances
- Cache stampede protection requires distributed lock

**3. Redis vs Database Query Cache:**

| Feature | Redis | MySQL Query Cache |
|---------|-------|-------------------|
| Granularity | Per-key | Per-query |
| TTL | Per-key | Global |
| Invalidation | Manual | Automatic |
| Performance | ~1ms | Variable |
| Complexity | Application-managed | Automatic |

**Choice: Redis because:**
- Fine-grained control (per-key TTL)
- Explicit invalidation
- Predictable performance
- Cache stampede protection

**Why Redis Specifically for This Project:**

1. **Read-Heavy Workload**
   - Redirects are read-heavy (90%+ reads)
   - Redis reduces DB load significantly
   - Sub-millisecond latency

2. **Cache Stampede Protection**
   - Distributed lock (SETNX)
   - Prevents DB thundering herd
   - Critical for hot keys

3. **Expiration Support**
   - Per-key TTL
   - Automatic cleanup
   - No manual eviction needed

4. **Persistence**
   - RDB snapshots
   - Cache survives restart
   - Faster warm-up

5. **Data Structures**
   - String for cache
   - Future: Sorted sets for trending URLs
   - Future: Hashes for analytics

**Redis Configuration in Project:**

```java
@Bean
public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf) {
    RedisTemplate<String, Object> tpl = new RedisTemplate<>();
    tpl.setConnectionFactory(cf);
    
    // String keys for human-readable debugging
    tpl.setKeySerializer(new StringRedisSerializer());
    
    // JSON values with type information
    tpl.setValueSerializer(new GenericJackson2JsonRedisSerializer(
        new ObjectMapper().findAndRegisterModules()
    ));
    
    return tpl;
}
```

**Cache Strategy:**

1. **Cache-Aside Pattern**
   - Application manages cache
   - Check cache first
   - Load from DB on miss
   - Populate cache

2. **TTL Strategy**
   - 24-hour TTL for cache entries
   - Prevents stale data
   - Automatic cleanup

3. **Key Strategy**
   - `url:{shortCode}` for URL cache
   - `lock:url:{shortCode}` for stampede lock
   - Human-readable for debugging

**Interview Tip:** Explain that Redis was chosen for its distributed nature, persistence, and rich feature set, which aligns with the project's scalability requirements.

---

### Q10: How would you scale this system to handle 10x traffic?

**Answer:**

**Current Bottlenecks:**

1. **Single MySQL Instance**
   - Read/write capacity limits
   - Single point of failure
   - Vertical scaling only

2. **Single Redis Instance**
   - Memory capacity limits
   - Single point of failure
   - Network bandwidth

3. **Single Application Instance**
   - CPU/memory limits
   - Single point of failure
   - Limited throughput

**Scaling Strategy:**

**1. Database Scaling**

**Read Replicas:**
```
Master (writes) → Replica 1 (reads)
              → Replica 2 (reads)
              → Replica 3 (reads)
```
- Redirects read from replicas
- Writes go to master
- 3-5x read scaling

**Sharding:**
```
Shard 1: short_code [A-F]
Shard 2: short_code [G-L]
Shard 3: short_code [M-R]
Shard 4: short_code [S-Z]
```
- Partition by short code range
- Each shard handles subset of data
- Linear write scaling

**Connection Pooling:**
- HikariCP (already configured)
- Optimize pool size
- Reduce connection overhead

**2. Cache Scaling**

**Redis Cluster:**
```
Redis Node 1 (slots 0-5460)
Redis Node 2 (slots 5461-10922)
Redis Node 3 (slots 10923-16383)
```
- Automatic sharding
- High availability
- Linear scaling

**Redis Replication:**
```
Master → Replica 1
       → Replica 2
```
- Read scaling
- Failover support

**Multi-Level Caching:**
```
L1: Local cache (Caffeine) - 1ms
L2: Redis cache - 5ms
L3: MySQL - 50ms
```
- Reduce Redis load
- Sub-millisecond for hot keys

**3. Application Scaling**

**Horizontal Scaling:**
```
Load Balancer → App Instance 1
              → App Instance 2
              → App Instance 3
              → App Instance 4
```
- Stateless design enables this
- 4-8x scaling with 4-8 instances
- Auto-scaling based on CPU/memory

**Load Balancer:**
- Round-robin or least-connections
- Health checks
- SSL termination

**4. Analytics Scaling**

**Message Queue:**
```
App → Kafka/RabbitMQ → Analytics Workers → MySQL
```
- Decouple analytics from redirects
- Buffer for burst traffic
- Consumer scaling independent

**Time-Series Database:**
- InfluxDB or TimescaleDB
- Optimized for time-series queries
- Better analytics performance

**Batch Processing:**
- Aggregate analytics periodically
- Reduce write load
- Pre-computed dashboards

**5. CDN for Redirects**

**Edge Caching:**
```
User → CDN Edge → Origin (if miss)
```
- Cache redirects at edge
- Reduce origin load
- Global latency improvement

**Implementation Priority:**

1. **Immediate (Week 1)**
   - Add read replicas
   - Horizontal app scaling
   - Optimize connection pools

2. **Short-term (Month 1)**
   - Redis cluster
   - Message queue for analytics
   - CDN integration

3. **Long-term (Month 3)**
   - Database sharding
   - Time-series database
   - Multi-level caching

**Monitoring & Metrics:**

- Cache hit ratio (target: >90%)
- Database query latency (target: <10ms)
- Thread pool utilization (target: <70%)
- Error rate (target: <0.1%)
- P95 latency (target: <50ms)

**Interview Tip:** Emphasize that scaling is iterative - start with quick wins (read replicas, horizontal scaling) before complex changes (sharding, time-series DB).

---

### Q11: What are the trade-offs in your system design?

**Answer:**

**Trade-off Analysis:**

**1. Consistency vs Availability (CAP Theorem)**

**Choice: AP (Availability + Partition Tolerance)**
- Cache can be stale
- Redirects always available
- Analytics eventually consistent

**Trade-off:**
- User might see expired URL briefly
- Better than 500 errors
- Acceptable for URL shortener

**2. Latency vs Accuracy**

**Choice: Prioritize Latency**
- Async analytics
- Denormalized click count
- Best-effort counters

**Trade-off:**
- Click count might be slightly off
- Exact count in analytics_log
- Acceptable for dashboards

**3. Complexity vs Performance**

**Choice: Moderate Complexity**
- Redis cache with stampede protection
- Async event processing
- Base62 encoding

**Trade-off:**
- More code to maintain
- Significant performance gain
- Worth it for read-heavy workload

**4. Storage vs Query Performance**

**Choice: Denormalization**
- click_count in url_mapping
- Full analytics in analytics_log

**Trade-off:**
- Duplicate storage
- Fast dashboard queries
- Acceptable storage cost

**5. Strong vs Weak Consistency**

**Choice: Eventual Consistency for Analytics**
- Async processing
- Separate thread pool
- No immediate guarantee

**Trade-off:**
- Analytics might lag
- Redirects not affected
- Acceptable for analytics

**6. Synchronous vs Async Processing**

**Choice: Async for Analytics**
- Event-driven
- Thread pool
- Non-blocking

**Trade-off:**
- Complexity of async code
- Better user experience
- Worth it for UX

**7. Monolith vs Microservices**

**Choice: Monolith (Current)**
- Single Spring Boot app
- Simpler deployment
- Easier development

**Trade-off:**
- Limited independent scaling
- Tight coupling
- Acceptable for current scale

**8. SQL vs NoSQL**

**Choice: SQL (MySQL)**
- Structured data
- ACID transactions
- Rich querying

**Trade-off:**
- Limited horizontal scaling
- Schema rigidity
- Acceptable for current needs

**9. Cache-Aside vs Write-Through**

**Choice: Cache-Aside**
- Application manages cache
- Explicit cache operations
- Flexible TTL

**Trade-off:**
- More application code
- Better control
- Worth it for flexibility

**10. Short vs Long URLs**

**Choice: Base62 (7 chars)**
- 62^7 = ~3.5 trillion URLs
- Compact and user-friendly
- Deterministic

**Trade-off:**
- Limited namespace
- Need to handle exhaustion
- Acceptable for years

**When to Re-evaluate:**

1. **Scale Changes**
   - If traffic grows 100x, consider microservices
   - If data grows 100x, consider sharding

2. **Requirements Change**
   - If strong consistency needed, reconsider async
   - If real-time analytics needed, reconsider event-driven

3. **Team Size Changes**
   - If team grows, microservices might help
   - If complexity increases, simplify

**Interview Tip:** Good engineers understand trade-offs and can justify decisions based on requirements, constraints, and context.

---

## Low-Level Design (LLD) Questions

### Q12: Explain the entity relationships and their types.

**Answer:**

**Entity Relationship Types:**

**1. Association (Knows About)**

**UrlRedirectController → UrlShortenerService**
```java
public class UrlRedirectController {
    private final UrlShortenerService service;
}
```
- Controller knows about service
- Service can exist without controller
- Lifecycle independent

**UrlShortenerService → UrlMappingRepository**
```java
public class UrlShortenerService {
    private final UrlMappingRepository repo;
}
```
- Service knows about repository
- Repository can exist without service
- Lifecycle independent

**AnalyticsLog → UrlMapping**
```java
public class AnalyticsLog {
    private String shortCode; // References UrlMapping
}
```
- Analytics log references URL mapping
- No foreign key constraint (performance)
- Logical association only

**2. Aggregation (Has But Lifecycle Independent)**

**UrlShortenerService has UrlMappingRepository**
- Service owns repository reference
- Repository can exist independently
- Service can be destroyed, repository remains

**UrlShortenerService has RedisTemplate**
- Service uses Redis template
- Redis can exist without service
- Independent lifecycle

**3. Composition (Owns, Same Lifecycle)**

**UrlAccessedEvent composed of primitives**
```java
public class UrlAccessedEvent {
    private final String shortCode;
    private final String ipAddress;
    // All primitives, same lifecycle
}
```
- Event owns these fields
- Fields don't exist without event
- Same lifecycle

**CachedUrl composed of primitives**
```java
public class CachedUrl {
    private String longUrl;
    private LocalDateTime expiresAt;
}
```
- DTO owns these fields
- Same lifecycle as cache entry

**4. Inheritance (Is-A)**

**UrlAccessedEvent extends ApplicationEvent**
```java
public class UrlAccessedEvent extends ApplicationEvent {
    // Is an ApplicationEvent
}
```
- Event is a Spring ApplicationEvent
- Inherits event functionality
- "Is-a" relationship

**UrlMappingRepository extends JpaRepository**
```java
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {
    // Is a JpaRepository
}
```
- Repository is a JpaRepository
- Inherits CRUD methods
- Interface inheritance

**5. Dependency (Requires)**

**UrlShortenerService depends on Spring @Value**
```java
@Value("${app.cache.ttl-hours:24}")
private long cacheTtlHours;
```
- Service requires configuration
- Cannot function without it
- Runtime dependency

**AnalyticsEventListener depends on AsyncConfig**
```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
public void onUrlAccessed(UrlAccessedEvent event) {
    // Requires executor to be configured
}
```
- Listener requires executor
- Cannot function without it
- Configuration dependency

**Relationship Diagram:**

```
┌──────────────────┐
│UrlRedirectController│
└────────┬─────────┘
         │ Association
         ↓
┌──────────────────┐
│UrlShortenerService│
└────────┬─────────┘
         │ Association
         ├──────────────┬──────────────┐
         ↓              ↓              ↓
┌──────────────┐ ┌──────────┐ ┌─────────────┐
│UrlMappingRepo│ │RedisTemplate│ │Base62Encoder│
└──────────────┘ └──────────┘ └─────────────┘

┌──────────────────┐
│AnalyticsLog      │
└────────┬─────────┘
         │ Association (no FK)
         ↓
┌──────────────────┐
│UrlMapping        │
└──────────────────┘

┌──────────────────┐
│UrlAccessedEvent  │
└────────┬─────────┘
         │ Inheritance
         ↓
┌──────────────────┐
│ApplicationEvent  │
└──────────────────┘
```

**Why These Relationships:**

1. **Association for Services**
   - Loose coupling
   - Testability
   - Flexibility

2. **No Foreign Key for Analytics**
   - Performance optimization
   - Avoids locking overhead
   - Append-only pattern

3. **Composition for DTOs**
   - Simplicity
   - Immutability
   - Clear ownership

4. **Inheritance for Framework**
   - Leverage framework features
   - Standard patterns
   - Code reuse

**Interview Tip:** Explain that relationship choices balance coupling, performance, and maintainability based on specific use cases.

---

### Q13: Explain the layered architecture and responsibility of each layer.

**Answer:**

**Layered Architecture:**

```
┌─────────────────────────────────┐
│   Presentation Layer            │
│   UrlRedirectController         │
│   - HTTP request/response       │
│   - Validation                  │
│   - Event publishing            │
└──────────────┬──────────────────┘
               │
┌──────────────▼──────────────────┐
│   Business Logic Layer          │
│   UrlShortenerService           │
│   - URL shortening logic        │
│   - Cache management            │
│   - Stampede protection         │
│                                 │
│   AnalyticsEventListener        │
│   - Async event processing      │
│   - Click counting              │
└──────────────┬──────────────────┘
               │
┌──────────────▼──────────────────┐
│   Data Access Layer             │
│   UrlMappingRepository          │
│   - CRUD operations             │
│   - Custom queries              │
│                                 │
│   AnalyticsLogRepository        │
│   - Append-only inserts         │
└──────────────┬──────────────────┘
               │
┌──────────────▼──────────────────┐
│   Infrastructure Layer          │
│   MySQL Database                │
│   - Persistent storage          │
│   - ACID transactions           │
│                                 │
│   Redis Cache                   │
│   - Read-through cache          │
│   - Distributed locks           │
│                                 │
│   Thread Pool                   │
│   - Async execution             │
│   - Back-pressure               │
└─────────────────────────────────┘
```

**Layer Responsibilities:**

**1. Presentation Layer (Controller)**

**Responsibilities:**
- Handle HTTP requests/responses
- Request validation
- Response serialization
- Event publishing
- CORS configuration

**Code Example:**
```java
@RestController
public class UrlRedirectController {
    // Handles HTTP
    public ResponseEntity<Map<String, Object>> create(@RequestBody CreateRequest body) {
        // Validation (implicit via record)
        UrlMapping m = service.shorten(body.longUrl(), body.expiresAt());
        // Response building
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    // Event publishing
    public ResponseEntity<Void> redirect(@PathVariable String shortCode, HttpServletRequest request) {
        publisher.publishEvent(new UrlAccessedEvent(...));
        return new ResponseEntity<>(headers, HttpStatus.FOUND);
    }
}
```

**What it SHOULD NOT do:**
- Business logic
- Database access
- Cache operations
- Complex calculations

**2. Business Logic Layer (Service)**

**Responsibilities:**
- Core business rules
- Cache management
- Transaction boundaries
- Coordination between repositories
- External service integration

**Code Example:**
```java
@Service
public class UrlShortenerService {
    // Business logic
    @Transactional
    public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
        // Two-step process for ID generation
        UrlMapping row = repo.saveAndFlush(row);
        row.setShortCode(encoder.encode(row.getId()));
        return repo.save(row);
    }
    
    // Cache management
    public Optional<String> resolve(String shortCode) {
        // Cache-aside pattern
        Object cached = redis.opsForValue().get(cacheKey);
        if (_cached != null) return cached;
        return loadFromDbWithStampedeLock(shortCode, cacheKey);
    }
}
```

**What it SHOULD NOT do:**
- HTTP handling
- Response serialization
- Database schema details

**3. Data Access Layer (Repository)**

**Responsibilities:**
- Database CRUD operations
- Query execution
- Result mapping
- Custom query definitions

**Code Example:**
```java
@Repository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {
    // Derived query
    Optional<UrlMapping> findByShortCode(String shortCode);
    
    // Custom query
    @Modifying
    @Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
    int incrementClickCount(@Param("code") String shortCode);
}
```

**What it SHOULD NOT do:**
- Business logic
- Cache operations
- HTTP handling

**4. Infrastructure Layer**

**Responsibilities:**
- Data persistence
- Caching
- Async execution
- External service integration

**Components:**
- **MySQL**: Persistent storage, ACID transactions
- **Redis**: Caching, distributed locks
- **Thread Pool**: Async execution

**Why Layered Architecture:**

1. **Separation of Concerns**
   - Each layer has single responsibility
   - Easy to understand and maintain

2. **Testability**
   - Mock layers for testing
   - Unit tests per layer

3. **Reusability**
   - Service can be used by multiple controllers
   - Repository can be used by multiple services

4. **Flexibility**
   - Change implementation without affecting other layers
   - Swap MySQL for PostgreSQL
   - Swap Redis for Memcached

5. **Scalability**
   - Scale layers independently
   - Add caching without changing business logic

**Layer Interaction Rules:**

1. **Downward Only**
   - Upper layers can call lower layers
   - Lower layers should not call upper layers

2. **No Skipping**
   - Controller → Service → Repository
   - Controller should not call Repository directly

3. **Interface-Based**
   - Depend on interfaces, not implementations
   - Enables mocking and swapping

**Interview Tip:** Explain that layered architecture is fundamental to maintainable software, and clear boundaries prevent code from becoming spaghetti.

---

### Q14: Explain the design patterns used in this project.

**Answer:**

**Design Patterns Used:**

**1. Repository Pattern**

**Implementation:**
```java
@Repository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {
    Optional<UrlMapping> findByShortCode(String shortCode);
}
```

**Purpose:**
- Abstract data access logic
- Provide CRUD operations
- Hide database details

**Benefits:**
- Separates business logic from data access
- Easy to test with mocks
- Type-safe queries
- Switchable implementations

**2. Service Layer Pattern**

**Implementation:**
```java
@Service
public class UrlShortenerService {
    @Transactional
    public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
        // Business logic
    }
}
```

**Purpose:**
- Encapsulate business logic
- Coordinate between repositories
- Manage transactions

**Benefits:**
- Reusable business logic
- Transaction management
- Clear separation from controllers
- Easy to test

**3. Dependency Injection Pattern**

**Implementation:**
```java
@RequiredArgsConstructor
public class UrlShortenerService {
    private final UrlMappingRepository repo;
    private final RedisTemplate<String, Object> redis;
}
```

**Purpose:**
- Provide dependencies externally
- Loose coupling
- Testability

**Benefits:**
- Easy to test with mocks
- Loose coupling
- Explicit dependencies
- Flexible configuration

**4. Cache-Aside Pattern**

**Implementation:**
```java
public Optional<String> resolve(String shortCode) {
    // 1. Check cache
    Object cached = redis.opsForValue().get(cacheKey);
    if (cached != null) return cached;
    
    // 2. Load from DB
    Optional<UrlMapping> found = repo.findByShortCode(shortCode);
    
    // 3. Populate cache
    redis.opsForValue().set(cacheKey, payload, ttl);
    return found.map(UrlMapping::getLongUrl);
}
```

**Purpose:**
- Application manages cache
- Reduce database load
- Improve performance

**Benefits:**
- Reduces database load
- Faster reads
- Flexible cache management
- Cache stampede protection

**5. Event-Driven Architecture**

**Implementation:**
```java
// Publisher
publisher.publishEvent(new UrlAccessedEvent(...));

// Listener
@Async
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // Async processing
}
```

**Purpose:**
- Decouple components
- Async processing
- Loose coupling

**Benefits:**
- Async processing doesn't block redirects
- Easy to add new event consumers
- Loose coupling between components
- Scalable event processing

**6. Builder Pattern**

**Implementation:**
```java
@Entity
@Builder
public class UrlMapping {
    private String longUrl;
    private LocalDateTime expiresAt;
}

// Usage
UrlMapping row = UrlMapping.builder()
    .longUrl(longUrl)
    .expiresAt(expiresAt)
    .build();
```

**Purpose:**
- Fluent object construction
- Optional parameters
- Readable code

**Benefits:**
- Readable object creation
- Optional parameters
- Immutable objects
- Complex construction logic

**7. DTO (Data Transfer Object) Pattern**

**Implementation:**
```java
public class CachedUrl implements Serializable {
    private String longUrl;
    private LocalDateTime expiresAt;
}

public record CreateRequest(String longUrl, LocalDateTime expiresAt) {}
```

**Purpose:**
- Lightweight objects for specific use cases
- Separate internal models from external contracts

**Benefits:**
- Reduced payload size
- Separation of concerns
- API versioning
- Security (hide internal fields)

**8. Strategy Pattern**

**Implementation:**
```java
// Rejection execution policy
exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
```

**Purpose:**
- Define algorithm family
- Interchangeable at runtime

**Benefits:**
- Flexible behavior
- Configurable strategies
- Easy to add new strategies

**9. Template Method Pattern**

**Implementation:**
```java
// Spring's JpaRepository
public interface UrlMappingRepository extends JpaRepository<UrlMapping, Long> {
    // Inherits template methods
}
```

**Purpose:**
- Define algorithm skeleton
- Subclasses implement specific steps

**Benefits:**
- Code reuse
- Consistent behavior
- Extensibility

**10. Singleton Pattern**

**Implementation:**
```java
@Component
public class Base62Encoder {
    // Spring beans are singletons by default
}
```

**Purpose:**
- Ensure single instance
- Shared state management

**Benefits:**
- Memory efficiency
- Consistent behavior
- Shared resources

**11. Proxy Pattern**

**Implementation:**
```java
// Spring creates proxies for @Transactional, @Async
@Transactional
public UrlMapping shorten(...) {
    // Method wrapped in transactional proxy
}
```

**Purpose:**
- Add behavior without changing class
- AOP (Aspect-Oriented Programming)

**Benefits:**
- Cross-cutting concerns
- Separation of concerns
- Reusable aspects

**12. Factory Pattern**

**Implementation:**
```java
@Bean
public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf) {
    RedisTemplate<String, Object> tpl = new RedisTemplate<>();
    // Configure and return
    return tpl;
}
```

**Purpose:**
- Create objects without specifying exact class
- Centralized object creation

**Benefits:**
- Centralized configuration
- Easy to change implementations
- Testable

**Pattern Selection Rationale:**

1. **Repository**: Standard for data access
2. **Service**: Standard for business logic
3. **DI**: Spring's core pattern
4. **Cache-Aside**: Best for read-heavy workloads
5. **Event-Driven**: Best for async processing
6. **Builder**: Lombok makes it easy
7. **DTO**: Standard for API contracts
8. **Strategy**: Flexible configuration
9. **Template Method**: Spring Data JPA
10. **Singleton**: Spring default
11. **Proxy**: Spring AOP
12. **Factory**: Spring @Bean

**Interview Tip:** Explain that patterns are tools, not goals. Use them when they solve real problems, not just to use patterns.

---

### Q15: How do you handle database constraints and indexes?

**Answer:**

**Database Constraints:**

**1. Primary Key Constraint**
```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
```

**SQL:**
```sql
CREATE TABLE url_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY
);
```

**Purpose:**
- Unique identifier for each row
- Clustered index (MySQL InnoDB)
- Referenced by foreign keys

**2. Unique Constraint**
```java
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_short_code", columnNames = "short_code"))
@Column(name = "short_code", nullable = false, unique = true)
private String shortCode;
```

**SQL:**
```sql
ALTER TABLE url_mapping 
ADD CONSTRAINT uk_short_code UNIQUE (short_code);
```

**Purpose:**
- Prevent duplicate short codes
- Database-level validation
- Automatic index creation

**3. Not Null Constraint**
```java
@Column(name = "short_code", nullable = false)
@Column(name = "long_url", nullable = false)
@Column(name = "created_at", nullable = false)
@Column(name = "click_count", nullable = false)
```

**SQL:**
```sql
CREATE TABLE url_mapping (
    short_code VARCHAR(16) NOT NULL,
    long_url TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    click_count BIGINT NOT NULL
);
```

**Purpose:**
- Ensure data integrity
- Prevent null values
- Application contract enforcement

**Database Indexes:**

**1. B-Tree Index on short_code**
```java
@Table(indexes = @Index(name = "idx_short_code", columnList = "short_code"))
```

**SQL:**
```sql
CREATE INDEX idx_short_code ON url_mapping(short_code);
```

**Purpose:**
- O(log N) lookup for redirects
- Critical for read performance
- Supports equality queries

**Query:**
```sql
SELECT * FROM url_mapping WHERE short_code = 'abc123';
```

**Performance:**
- Without index: O(N) full table scan
- With index: O(log N) index lookup

**2. B-Tree Index on expires_at**
```java
@Table(indexes = @Index(name = "idx_expires_at", columnList = "expires_at"))
```

**SQL:**
```sql
CREATE INDEX idx_expires_at ON url_mapping(expires_at);
```

**Purpose:**
- Efficient range queries for expiration
- Support cleanup jobs
- Time-based analytics

**Query:**
```sql
SELECT * FROM url_mapping WHERE expires_at < NOW();
```

**Performance:**
- Without index: O(N) full table scan
- With index: O(log N) index lookup + range scan

**3. Composite Index for Analytics**
```sql
CREATE INDEX idx_al_short_code ON analytics_log(short_code);
CREATE INDEX idx_al_accessed_at ON analytics_log(accessed_at);
```

**Purpose:**
- Fast analytics queries
- Support time-based filtering
- Per-URL analytics

**Query:**
```sql
SELECT * FROM analytics_log 
WHERE short_code = 'abc123' 
AND accessed_at > '2024-01-01';
```

**Index Selection Strategy:**

**1. Query Analysis**
- Identify slow queries
- Check EXPLAIN output
- Monitor query performance

**2. Index Types**
- **B-Tree**: Default, good for equality/range
- **Hash**: Good for equality only
- **Full-text**: Good for text search
- **Spatial**: Good for geo data

**3. Index Trade-offs**
- **Pros**: Faster reads
- **Cons**: Slower writes, more storage

**Index Maintenance:**

**1. Monitor Index Usage**
```sql
-- Check index usage
SELECT * FROM sys.schema_index_statistics;
```

**2. Remove Unused Indexes**
- Drop indexes not used
- Reduce write overhead
- Save storage

**3. Rebuild Fragmented Indexes**
```sql
-- Rebuild index
ALTER TABLE url_mapping ENGINE=InnoDB;
```

**Constraint Violation Handling:**

**1. Application Level**
```java
// Validate before insert
if (repo.findByShortCode(shortCode).isPresent()) {
    throw new DuplicateShortCodeException();
}
```

**2. Database Level**
```java
try {
    repo.save(mapping);
} catch (DataIntegrityViolationException e) {
    // Handle constraint violation
}
```

**3. Retry Logic**
```java
@Retryable(value = DataIntegrityViolationException.class, maxAttempts = 3)
public UrlMapping shorten(...) {
    return repo.save(mapping);
}
```

**Interview Tip:** Explain that constraints ensure data integrity at the database level, while indexes optimize query performance. Both are critical for production systems.

---

## Algorithms & Data Structures

### Q16: Explain the Base62 encoding algorithm and its time complexity.

**Answer:**

**Base62 Encoding Algorithm:**

**Purpose:**
- Convert numeric database ID to compact string
- URL-safe characters (no special characters)
- Deterministic 1-to-1 mapping

**Algorithm:**

```java
public String encode(long id) {
    if (id < 0) {
        throw new IllegalArgumentException("ID must be non-negative");
    }
    if (id == 0) {
        return String.valueOf(ALPHABET.charAt(0));
    }
    
    StringBuilder sb = new StringBuilder();
    while (id > 0) {
        sb.append(ALPHABET.charAt((int) (id % BASE)));
        id /= BASE;
    }
    return sb.reverse().toString();
}
```

**Step-by-Step Example:**

**Encode 72:**
```
ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"
BASE = 62

Step 1: 72 % 62 = 10 → ALPHABET[10] = 'a'
        72 / 62 = 1
        StringBuilder = "a"

Step 2: 1 % 62 = 1 → ALPHABET[1] = '1'
        1 / 62 = 0
        StringBuilder = "a1"

Step 3: Reverse → "1a"
```

**Decode "1a":**
```java
public long decode(String shortCode) {
    long id = 0L;
    for (int i = 0; i < shortCode.length(); i++) {
        int digit = ALPHABET.indexOf(shortCode.charAt(i));
        id = id * BASE + digit;
    }
    return id;
}
```

```
Step 1: '1' = 1
        id = 0 * 62 + 1 = 1

Step 2: 'a' = 10
        id = 1 * 62 + 10 = 72
```

**Time Complexity Analysis:**

**Encode:**
- **Loop iterations**: O(log₆₂(n))
- **Each iteration**: O(1) (modulo, division, append)
- **Reverse**: O(log₆₂(n))
- **Total**: O(log₆₂(n))

**Decode:**
- **Loop iterations**: O(k) where k = string length
- **Each iteration**: O(1) (indexOf, multiplication, addition)
- **Total**: O(k) = O(log₆₂(n))

**Space Complexity:**

**Encode:**
- **StringBuilder**: O(log₆₂(n))
- **Total**: O(log₆₂(n))

**Decode:**
- **No additional space** (except loop variable)
- **Total**: O(1)

**Why Base62:**

1. **URL-Safe**
   - No special characters (+, /, =)
   - No padding
   - Safe for URLs

2. **Compact**
   - 62 characters vs 10 (decimal)
   - 7 chars encode ~3.5 trillion IDs
   - Shorter URLs

3. **Deterministic**
   - 1-to-1 mapping
   - No collisions
   - Reversible

4. **Human-Readable**
   - Alphanumeric characters
   - Easy to type
   - No confusion

**Comparison:**

| Encoding | Chars | Max Value (7 chars) | URL-Safe | Padding |
|----------|-------|---------------------|----------|---------|
| Base10   | 10    | 10,000,000          | Yes      | No      |
| Base16   | 16    | 268,435,456         | Yes      | No      |
| Base32   | 32    | 34,359,738,368      | Yes      | Yes     |
| Base62   | 62    | 3,521,614,606,208   | Yes      | No      |
| Base64   | 64    | 4,398,046,511,104   | No       | Yes     |

**Interview Tip:** Explain that Base62 is optimal for URL shortening - compact, URL-safe, and deterministic. The O(log n) complexity is excellent for this use case.

---

### Q17: Explain the cache stampede protection algorithm.

**Answer:**

**Cache Stampede Problem:**

**Scenario:**
1. Cache entry expires
2. 1000 concurrent requests arrive
3. All 1000 miss cache
4. All 1000 query database
5. Database overwhelmed

**Solution: Distributed Lock with SETNX**

**Algorithm:**

```java
private Optional<String> loadFromDbWithStampedeLock(String shortCode, String cacheKey) {
    String lockKey = LOCK_PREFIX + shortCode;
    
    // 1. Try to acquire lock
    Boolean acquired = redis.opsForValue()
        .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds));
    
    if (Boolean.FALSE.equals(acquired)) {
        // 2. Lock failed - spin and retry cache
        for (int i = 0; i < 20; i++) {
            try { 
                Thread.sleep(25); 
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
            Object c = redis.opsForValue().get(cacheKey);
            if (c instanceof CachedUrl cu && !isExpired(cu.getExpiresAt())) {
                return Optional.of(cu.getLongUrl());
            }
        }
        // 3. Spin failed - fall through to DB
    }
    
    try {
        // 4. Acquired lock or spin failed - query DB
        Optional<UrlMapping> found = repo.findByShortCode(shortCode);
        if (found.isEmpty()) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        UrlMapping m = found.get();
        if (isExpired(m.getExpiresAt())) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        
        // 5. Populate cache
        CachedUrl payload = new CachedUrl(m.getLongUrl(), m.getExpiresAt());
        redis.opsForValue().set(cacheKey, payload, cacheTtlHours, TimeUnit.HOURS);
        return Optional.of(m.getLongUrl());
    } finally {
        // 6. Release lock if acquired
        if (Boolean.TRUE.equals(acquired)) {
            redis.delete(lockKey);
        }
    }
}
```

**Step-by-Step Flow:**

**Thread A (First to arrive):**
```
1. Cache miss
2. SETNX lock:url:abc → SUCCESS (acquires lock)
3. Query DB
4. SET url:abc (populate cache)
5. DEL lock:url:abc (release lock)
6. Return result
```

**Thread B (Arrives during lock):**
```
1. Cache miss
2. SETNX lock:url:abc → FAIL (lock held by A)
3. Spin: sleep 25ms
4. GET url:abc → FOUND (populated by A)
5. Return result
```

**Thread C (Arrives after lock timeout):**
```
1. Cache miss
2. SETNX lock:url:abc → SUCCESS (A's lock expired)
3. Query DB
4. SET url:abc
5. DEL lock:url:abc
6. Return result
```

**Time Complexity Analysis:**

**Best Case (Cache Hit):**
- Redis GET: O(1)
- **Total**: O(1)

**Normal Case (Lock Acquired):**
- SETNX: O(1)
- DB Query: O(log N) (indexed)
- SET cache: O(1)
- DEL lock: O(1)
- **Total**: O(log N)

**Worst Case (Lock Failed, Spin):**
- SETNX: O(1)
- Spin: 20 × 25ms = 500ms
- DB Query: O(log N)
- SET cache: O(1)
- DEL lock: O(1)
- **Total**: O(log N) + 500ms

**Space Complexity:**
- Lock entry: O(1)
- Cache entry: O(1)
- **Total**: O(1)

**Why This Works:**

1. **Single DB Query**
   - Only one thread queries DB per cache miss
   - Others wait and retry cache
   - Prevents thundering herd

2. **Distributed Lock**
   - Works across multiple instances
   - Redis provides coordination
   - No single point of failure

3. **Graceful Degradation**
   - If spin fails, still query DB
   - Correctness over latency
   - Never returns wrong data

4. **Lock Expiration**
   - Prevents deadlocks
   - Lock auto-releases after 5 seconds
   - Handles crashes

**Alternatives Considered:**

**1. Request Coalescing (Not Used)**
- Merge concurrent requests
- Complex to implement
- Not needed for this scale

**2. Lock with Lease (Not Used)**
- Similar to SETNX
- More complex
- SETNX sufficient

**3. Hot Key Reload (Not Used)**
- Proactively refresh expiring keys
- Complex to implement
- Not needed for current traffic

**Interview Tip:** Explain that cache stampede protection is critical for read-heavy systems, and distributed locks via Redis SETNX provide a simple, effective solution.

---

### Q18: Explain the atomic click counting algorithm.

**Answer:**

**Problem: Race Condition**

**Naive Approach (WRONG):**
```java
// Thread 1
UrlMapping m = repo.findByShortCode(code);
long count = m.getClickCount();
m.setClickCount(count + 1);
repo.save(m);

// Thread 2 (concurrent)
UrlMapping m = repo.findByShortCode(code);
long count = m.getClickCount(); // Reads old value
m.setClickCount(count + 1); // Overwrites Thread 1's increment
repo.save(m);
```

**Result:** Lost increment, click count inaccurate

**Solution: Database-Level Atomic Update**

**Algorithm:**
```java
@Modifying
@Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
int incrementClickCount(@Param("code") String shortCode);
```

**Generated SQL:**
```sql
UPDATE url_mapping 
SET click_count = click_count + 1 
WHERE short_code = 'abc123';
```

**How It Works:**

1. **Database Lock**
   - Row-level lock during update
   - Only one transaction updates at a time
   - Others wait for lock release

2. **Atomic Operation**
   - Read and increment in single operation
   - No read-modify-write gap
   - No race condition

3. **Transaction Isolation**
   - Each update sees consistent state
   - No dirty reads
   - No lost updates

**Time Complexity:**

- **Index Lookup**: O(log N) (short_code indexed)
- **Row Lock**: O(1)
- **Update**: O(1)
- **Total**: O(log N)

**Space Complexity:**
- **O(1)** (no additional storage)

**Concurrency Handling:**

**Scenario: 100 concurrent requests**
```
Time  T1: Request 1 acquires lock, increments to 1
Time  T2: Request 2 waits for lock
Time  T3: Request 3 waits for lock
...
Time T100: Request 100 waits for lock

Time T101: Request 1 releases lock, count = 1
Time T102: Request 2 acquires lock, increments to 2
Time T103: Request 2 releases lock, count = 2
...
Time T200: Request 100 releases lock, count = 100
```

**Result:** All increments preserved, accurate count

**Alternatives Considered:**

**1. Optimistic Locking (Not Used)**
```java
@Version
private Long version;

// Check version on update
UPDATE url_mapping SET click_count = ?, version = ? + 1 
WHERE id = ? AND version = ?
```
- Pros: No locking
- Cons: Retry on conflict, more complex
- Not needed: Write rate moderate

**2. Pessimistic Locking (Not Used)**
```java
@Transactional
public void increment(String code) {
    UrlMapping m = repo.findByShortCodeWithLock(code);
    m.setClickCount(m.getClickCount() + 1);
    repo.save(m);
}
```
- Pros: Simple
- Cons: Holds lock longer, less concurrency
- Not needed: Atomic update sufficient

**3. Redis Counter (Not Used)**
```java
redis.opsForValue().increment("clicks:" + code);
```
- Pros: Very fast
- Cons: Not persistent, eventual consistency
- Not needed: Database atomic update fast enough

**Why Atomic Update:**

1. **Simple**
   - Single JPQL query
   - No complex logic
   - Easy to understand

2. **Accurate**
   - No lost increments
   - Database guarantees
   - No retries needed

3. **Performant**
   - Indexed lookup
   - Row-level lock
   - Minimal overhead

4. **Durable**
   - Persistent in database
   - Survives restarts
   - Source of truth

**Interview Tip:** Explain that atomic database operations are the simplest solution for race conditions when the operation can be expressed as a single SQL statement.

---

### Q19: What data structures are used and why?

**Answer:**

**Data Structures Used:**

**1. StringBuilder (Base62 Encoding)**

**Usage:**
```java
StringBuilder sb = new StringBuilder();
while (id > 0) {
    sb.append(ALPHABET.charAt((int) (id % BASE)));
    id /= BASE;
}
return sb.reverse().toString();
```

**Why StringBuilder:**
- **Mutable**: Efficient for repeated appends
- **O(1) amortized append**: Better than String concatenation
- **Reverse method**: Built-in reversal
- **Thread-local**: Created per method call, thread-safe

**Alternative (String concatenation):**
```java
String result = "";
while (id > 0) {
    result = ALPHABET.charAt((int) (id % BASE)) + result; // O(n) per iteration
}
```
- **Problem**: O(n²) total time
- **Solution**: StringBuilder O(n) total time

**2. LinkedHashMap (Controller Response)**

**Usage:**
```java
Map<String, Object> response = new LinkedHashMap<>();
response.put("shortCode", m.getShortCode());
response.put("shortUrl", baseUrl + m.getShortCode());
response.put("longUrl", m.getLongUrl());
```

**Why LinkedHashMap:**
- **Insertion order**: Preserves order for JSON response
- **Predictable output**: Consistent JSON structure
- **O(1) operations**: Same as HashMap

**Alternative (HashMap):**
```java
Map<String, Object> response = new HashMap<>();
// Order not guaranteed
```
- **Problem**: Unpredictable JSON order
- **Solution**: LinkedHashMap for consistent order

**3. Optional (Service Layer)**

**Usage:**
```java
public Optional<String> resolve(String shortCode) {
    // ...
    return Optional.of(c.getLongUrl());
}

public Optional<UrlMapping> findByShortCode(String shortCode) {
    // ...
}
```

**Why Optional:**
- **Null safety**: Explicitly represents absence
- **Functional API**: map, filter, orElse
- **Documentation**: Clearly indicates nullable return
- **Chainable**: Fluent API

**Alternative (Null return):**
```java
public String resolve(String shortCode) {
    // ...
    return null; // Not clear
}
```
- **Problem**: Null ambiguous
- **Solution**: Optional clearly indicates absence

**4. ArrayList (Spring Data JPA)**

**Usage:**
```java
// Implicit in Spring Data JPA
List<UrlMapping> findAll();
```

**Why ArrayList:**
- **Dynamic sizing**: Grows as needed
- **O(1) random access**: Fast lookups
- **O(1) amortized append**: Efficient inserts
- **Default in Spring**: Standard collection

**5. HashMap (Internal Spring)**

**Usage:**
```java
// Spring uses HashMap internally for bean storage
// Redis uses HashMap for hash data structures
```

**Why HashMap:**
- **O(1) average lookup**: Fast key access
- **O(1) average insert**: Fast inserts
- **Flexible keys**: Any object as key

**6. B-Tree (Database Indexes)**

**Usage:**
```sql
CREATE INDEX idx_short_code ON url_mapping(short_code);
```

**Why B-Tree:**
- **O(log N) lookup**: Fast searches
- **Range queries**: Efficient for ranges
- **Balanced**: Consistent performance
- **Disk-friendly**: Minimizes disk I/O

**7. Queue (Thread Pool)**

**Usage:**
```java
exec.setQueueCapacity(500);
```

**Why Queue:**
- **FIFO order**: Fair task scheduling
- **Bounded**: Prevents unbounded growth
- **Blocking**: Threads wait when full

**Data Structure Selection Criteria:**

1. **Time Complexity**
   - O(1) preferred for hot paths
   - O(log N) acceptable for lookups
   - O(n) avoided

2. **Space Complexity**
   - Minimize memory usage
   - Consider cache locality
   - Avoid unnecessary copies

3. **Thread Safety**
   - Immutable for shared data
   - Thread-local for temporary data
   - Synchronized for concurrent access

4. **API Requirements**
   - Order preservation? → LinkedHashMap
   - Null safety? → Optional
   - Random access? → ArrayList

**Interview Tip:** Explain that data structure choices impact performance, readability, and correctness. Always consider time/space complexity and thread safety.

---

## Annotations Deep Dive

### Q20: Explain JPA annotations used in this project.

**Answer:**

**JPA Annotations:**

**1. @Entity**

**Usage:**
```java
@Entity
public class UrlMapping {
    // ...
}
```

**Purpose:**
- Marks class as JPA entity
- Maps to database table
- Enables persistence

**Generated SQL:**
```sql
CREATE TABLE url_mapping ( ... );
```

**2. @Table**

**Usage:**
```java
@Table(
    name = "url_mapping",
    uniqueConstraints = @UniqueConstraint(name = "uk_short_code", columnNames = "short_code"),
    indexes = {
        @Index(name = "idx_short_code", columnList = "short_code"),
        @Index(name = "idx_expires_at", columnList = "expires_at")
    }
)
```

**Purpose:**
- Customizes table mapping
- Defines constraints
- Creates indexes

**Generated SQL:**
```sql
CREATE TABLE url_mapping (
    ...
    CONSTRAINT uk_short_code UNIQUE (short_code)
);
CREATE INDEX idx_short_code ON url_mapping(short_code);
CREATE INDEX idx_expires_at ON url_mapping(expires_at);
```

**3. @Id**

**Usage:**
```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;
```

**Purpose:**
- Marks primary key
- Enables auto-generation

**Generated SQL:**
```sql
id BIGINT AUTO_INCREMENT PRIMARY KEY
```

**4. @GeneratedValue**

**Strategies:**
- **IDENTITY**: Database auto-increment (MySQL)
- **SEQUENCE**: Database sequence (PostgreSQL, Oracle)
- **TABLE**: Separate table for IDs
- **AUTO**: JPA provider chooses

**Choice: IDENTITY**
- Simple and reliable
- No sequence objects needed
- Good for MySQL

**5. @Column**

**Usage:**
```java
@Column(name = "short_code", nullable = false, length = 16, unique = true)
private String shortCode;

@Column(name = "long_url", nullable = false, columnDefinition = "TEXT")
private String longUrl;
```

**Purpose:**
- Customizes column mapping
- Defines constraints
- Specifies data types

**Parameters:**
- **name**: Column name
- **nullable**: Whether null allowed
- **length**: String length
- **unique**: Unique constraint
- **columnDefinition**: Custom SQL type

**6. @Index**

**Usage:**
```java
@Index(name = "idx_short_code", columnList = "short_code")
```

**Purpose:**
- Creates database index
- Improves query performance

**Generated SQL:**
```sql
CREATE INDEX idx_short_code ON url_mapping(short_code);
```

**7. @PrePersist**

**Usage:**
```java
@PrePersist
void onCreate() {
    if (createdAt == null) createdAt = LocalDateTime.now();
    if (clickCount == null) clickCount = 0L;
}
```

**Purpose:**
- Lifecycle callback before persist
- Sets default values
- Validates state

**Lifecycle Callbacks:**
- **@PrePersist**: Before save
- **@PostPersist**: After save
- **@PreUpdate**: Before update
- **@PostUpdate**: After update
- **@PreRemove**: Before delete
- **@PostRemove**: After delete
- **@PostLoad**: After load from DB

**8. @Transient**

**Not used in project, but important:**
```java
@Transient
private String computedField; // Not persisted
```

**Purpose:**
- Excludes field from persistence
- Computed or temporary fields

**9. @Enumerated**

**Not used in project, but important:**
```java
@Enumerated(EnumType.STRING)
private Status status;
```

**Purpose:**
- Maps enum to database
- STRING stores enum name
- ORDINAL stores enum index

**10. @Temporal**

**Not used (LocalDateTime handles this):**
```java
@Temporal(TemporalType.TIMESTAMP)
private Date createdAt;
```

**Purpose:**
- Maps Date/Calendar to database
- For legacy Date types

**Annotation Order:**
```java
@Entity
@Table(...)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UrlMapping {
    @Id
    @GeneratedValue(...)
    @Column(...)
    private Long id;
    
    @PrePersist
    void onCreate() { ... }
}
```

**Best Practices:**

1. **Always specify @Table name**
   - Avoids default naming
   - Clear intent

2. **Use @Column for customization**
   - Explicit constraints
   - Clear data types

3. **Use @PrePersist for defaults**
   - Centralized logic
   - Consistent state

4. **Index frequently queried columns**
   - Performance optimization
   - Avoid full table scans

**Interview Tip:** Explain that JPA annotations provide declarative mapping, reducing boilerplate and making the code more maintainable.

---

### Q21: Explain Spring annotations for transactions and async.

**Answer:**

**Transaction Annotations:**

**1. @Transactional**

**Usage:**
```java
@Transactional
public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    // Transactional method
}
```

**Attributes:**
```java
@Transactional(
    propagation = Propagation.REQUIRED,  // Default
    isolation = Isolation.DEFAULT,       // Default
    timeout = 30,                        // Seconds
    readOnly = false,                   // Default
    rollbackFor = RuntimeException.class // Default
)
```

**Propagation Types:**
- **REQUIRED**: Join existing or create new (default)
- **REQUIRES_NEW**: Always create new
- **SUPPORTS**: Join if exists, else non-transactional
- **NOT_SUPPORTED**: Non-transactional
- **MANDATORY**: Must have existing transaction
- **NEVER**: Must not have transaction
- **NESTED**: Nested transaction

**Isolation Levels:**
- **DEFAULT**: Database default
- **READ_UNCOMMITTED**: Dirty reads possible
- **READ_COMMITTED**: No dirty reads (MySQL default)
- **REPEATABLE_READ**: No dirty/non-repeatable reads
- **SERIALIZABLE**: Full isolation

**Rollback Rules:**
- **RuntimeException**: Rolls back by default
- **Checked Exception**: No rollback by default
- **Customize**: `rollbackFor = Exception.class`

**Usage in Project:**
```java
@Transactional
public UrlMapping shorten(...) {
    // Two DB operations must be atomic
    row = repo.saveAndFlush(row);  // Insert
    row.setShortCode(encoder.encode(row.getId()));
    return repo.save(row);         // Update
}
```

**Why @Transactional:**
- **Atomicity**: Both operations succeed or both fail
- **Consistency**: No partial state
- **Isolation**: Concurrent transactions don't interfere
- **Durability**: Committed changes persist

**2. @EnableAsync**

**Usage:**
```java
@EnableAsync
@SpringBootApplication
public class UrlShortenerApplication {
    // ...
}
```

**Purpose:**
- Enables Spring's async method execution
- Required for @Async to work
- Configures async support

**3. @Async**

**Usage:**
```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // Async execution
}
```

**Attributes:**
```java
@Async(
    value = "analyticsExecutor",  // Executor bean name
    timeout = 5000                // Timeout in milliseconds
)
```

**Executor Selection:**
- **Default**: Spring's default executor
- **Custom**: Specify executor bean name
- **None**: Uses configured default

**Return Types:**
- **void**: Fire and forget
- **Future**: Async result
- **CompletableFuture**: Modern async

**Usage in Project:**
```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
public void onUrlAccessed(UrlAccessedEvent event) {
    // Runs on analytics thread pool
    analyticsLogRepository.save(logRow);
    urlMappingRepository.incrementClickCount(event.getShortCode());
}
```

**Why @Async:**
- **Non-blocking**: HTTP thread returns immediately
- **Parallelism**: Multiple tasks run concurrently
- **Scalability**: Better resource utilization

**4. @EventListener**

**Usage:**
```java
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // Event listener
}
```

**Attributes:**
```java
@EventListener(
    condition = "#event.shortCode.length() > 3"  // SpEL condition
)
```

**Event Types:**
- **ApplicationEvent**: Spring events
- **Custom Events**: Domain events
- **Payload Events**: Simple objects

**Usage in Project:**
```java
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    // Listens to UrlAccessedEvent
}
```

**Combination:**
```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
@Transactional
public void onUrlAccessed(UrlAccessedEvent event) {
    // Async + Event Listener + Transactional
}
```

**Execution Order:**
1. Event published
2. Listener invoked
3. Async executor picks up task
4. Transaction started
5. Method executed
6. Transaction committed
7. Task complete

**Best Practices:**

1. **@Transactional on service methods**
   - Business logic layer
   - Not on controllers

2. **@Async on event listeners**
   - Non-blocking operations
   - Fire-and-forget tasks

3. **Specify executor for @Async**
   - Avoid default executor
   - Custom thread pool

4. **Keep transactions short**
   - Minimize database operations
   - Avoid external calls

**Interview Tip:** Explain that @Transactional ensures data consistency, while @Async improves performance by offloading work to separate threads.

---

## Time Complexity Analysis

### Q22: Analyze time complexity of all major operations.

**Answer:**

**Operation Time Complexity Analysis:**

**1. URL Shortening (shorten)**

```java
@Transactional
public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    UrlMapping row = UrlMapping.builder()
        .longUrl(longUrl)
        .expiresAt(expiresAt)
        .clickCount(0L)
        .shortCode("__pending__")
        .build();
    row = repo.saveAndFlush(row);              // O(1) - Insert
    row.setShortCode(encoder.encode(row.getId())); // O(log n) - Base62 encode
    return repo.save(row);                     // O(1) - Update
}
```

**Breakdown:**
- **Builder pattern**: O(1)
- **saveAndFlush (INSERT)**: O(1) - Append to table
- **Base62 encode**: O(log₆₂(n)) - While loop
- **save (UPDATE)**: O(log n) - Index lookup + update

**Total**: O(log n)

**Where n = database ID**

**2. URL Resolution - Cache Hit (resolve)**

```java
public Optional<String> resolve(String shortCode) {
    String cacheKey = CACHE_PREFIX + shortCode;
    Object cached = redis.opsForValue().get(cacheKey); // O(1)
    if (cached instanceof CachedUrl c) {
        if (isExpired(c.getExpiresAt())) {           // O(1)
            redis.delete(cacheKey);                   // O(1)
            return Optional.empty();
        }
        return Optional.of(c.getLongUrl());           // O(1)
    }
    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

**Breakdown:**
- **Redis GET**: O(1) - Hash table lookup
- **Expiration check**: O(1) - Comparison
- **Redis DELETE**: O(1) - Hash table delete

**Total**: O(1)

**3. URL Resolution - Cache Miss (resolve)**

```java
private Optional<String> loadFromDbWithStampedeLock(String shortCode, String cacheKey) {
    String lockKey = LOCK_PREFIX + shortCode;
    Boolean acquired = redis.opsForValue()
        .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds)); // O(1)
    
    if (Boolean.FALSE.equals(acquired)) {
        for (int i = 0; i < 20; i++) {              // O(20) = O(1)
            Thread.sleep(25);                        // Constant time
            Object c = redis.opsForValue().get(cacheKey); // O(1)
            if (c instanceof CachedUrl cu && !isExpired(cu.getExpiresAt())) {
                return Optional.of(cu.getLongUrl());
            }
        }
    }
    
    try {
        Optional<UrlMapping> found = repo.findByShortCode(shortCode); // O(log n)
        if (found.isEmpty()) {
            redis.delete(cacheKey);                   // O(1)
            return Optional.empty();
        }
        UrlMapping m = found.get();
        if (isExpired(m.getExpiresAt())) {            // O(1)
            redis.delete(cacheKey);                   // O(1)
            return Optional.empty();
        }
        CachedUrl payload = new CachedUrl(m.getLongUrl(), m.getExpiresAt()); // O(1)
        redis.opsForValue().set(cacheKey, payload, cacheTtlHours, TimeUnit.HOURS); // O(1)
        return Optional.of(m.getLongUrl());
    } finally {
        if (Boolean.TRUE.equals(acquired)) {
            redis.delete(lockKey);                    // O(1)
        }
    }
}
```

**Breakdown:**
- **Redis SETNX**: O(1)
- **Spin loop**: O(20) = O(1)
- **Redis GET (spin)**: O(1)
- **findByShortCode**: O(log n) - B-Tree index lookup
- **Redis SET**: O(1)
- **Redis DELETE**: O(1)

**Total**: O(log n)

**Where n = number of URL mappings**

**4. Base62 Encoding (encode)**

```java
public String encode(long id) {
    if (id == 0) return String.valueOf(ALPHABET.charAt(0)); // O(1)
    
    StringBuilder sb = new StringBuilder();
    while (id > 0) {                                  // O(log₆₂(n)) iterations
        sb.append(ALPHABET.charAt((int) (id % BASE)));  // O(1)
        id /= BASE;                                    // O(1)
    }
    return sb.reverse().toString();                    // O(log₆₂(n))
}
```

**Breakdown:**
- **While loop**: O(log₆₂(n)) iterations
- **Each iteration**: O(1) (modulo, division, append)
- **Reverse**: O(log₆₂(n))

**Total**: O(log₆₂(n))

**Where n = ID value**

**5. Base62 Decoding (decode)**

```java
public long decode(String shortCode) {
    long id = 0L;
    for (int i = 0; i < shortCode.length(); i++) {    // O(k) iterations
        int digit = ALPHABET.indexOf(shortCode.charAt(i)); // O(1)
        id = id * BASE + digit;                        // O(1)
    }
    return id;
}
```

**Breakdown:**
- **For loop**: O(k) iterations
- **Each iteration**: O(1) (indexOf, multiplication, addition)

**Total**: O(k) = O(log₆₂(n))

**Where k = string length, n = decoded ID**

**6. Click Count Increment (incrementClickCount)**

```java
@Modifying
@Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
int incrementClickCount(@Param("code") String shortCode);
```

**Breakdown:**
- **Index lookup**: O(log n) - B-Tree index on short_code
- **Row lock**: O(1)
- **Update**: O(1)

**Total**: O(log n)

**Where n = number of URL mappings**

**7. Analytics Log Insert (save)**

```java
analyticsLogRepository.save(logRow);
```

**Breakdown:**
- **INSERT**: O(1) - Append to table
- **Index updates**: O(log n) - Update indexes

**Total**: O(log n)

**Where n = number of analytics logs**

**Summary Table:**

| Operation | Time Complexity | Notes |
|-----------|----------------|-------|
| shorten | O(log n) | DB insert + Base62 encode |
| resolve (cache hit) | O(1) | Redis lookup |
| resolve (cache miss) | O(log n) | DB query + cache populate |
| encode | O(log₆₂(n)) | Base62 conversion |
| decode | O(k) | String length |
| incrementClickCount | O(log n) | Indexed update |
| save analytics | O(log n) | Insert + index update |

**Where:**
- n = number of records in table
- k = string length
- log₆₂(n) = log base 62 of n

**Performance Characteristics:**

**Best Case:**
- Cache hit: O(1) - Sub-millisecond

**Average Case:**
- Cache miss: O(log n) - ~5-10ms

**Worst Case:**
- Cache miss + lock contention: O(log n) + 500ms spin

**Optimization Opportunities:**

1. **Improve Cache Hit Ratio**
   - Increase TTL
   - Pre-warm cache
   - Multi-level caching

2. **Reduce DB Operations**
   - Batch inserts
   - Connection pooling
   - Read replicas

3. **Optimize Indexes**
   - Composite indexes
   - Covering indexes
   - Index-only scans

**Interview Tip:** Explain that time complexity analysis helps identify bottlenecks. The O(1) cache hit is critical for performance, while O(log n) DB operations are acceptable with proper indexing.

---

### Q23: Analyze space complexity of data structures used.

**Answer:**

**Space Complexity Analysis:**

**1. UrlMapping Entity**

```java
@Entity
public class UrlMapping {
    private Long id;              // 8 bytes
    private String shortCode;     // ~16 bytes + overhead
    private String longUrl;       // Variable (average 100 bytes)
    private LocalDateTime createdAt;  // ~16 bytes
    private LocalDateTime expiresAt;  // ~16 bytes (nullable)
    private Long clickCount;      // 8 bytes
}
```

**Space per Entity:**
- **Fixed fields**: 8 + 8 + 8 + 16 = 40 bytes
- **shortCode**: 16 + overhead ≈ 48 bytes
- **longUrl**: Variable, average 100 + overhead ≈ 120 bytes
- **expiresAt**: 16 bytes (nullable)
- **Total per row**: ~224 bytes

**Database Storage:**
- **1 million URLs**: ~224 MB
- **10 million URLs**: ~2.24 GB
- **100 million URLs**: ~22.4 GB

**2. AnalyticsLog Entity**

```java
@Entity
public class AnalyticsLog {
    private Long id;              // 8 bytes
    private String shortCode;     // ~16 bytes
    private String ipAddress;     // ~16 bytes
    private String userAgent;     // ~100 bytes (truncated)
    private String referer;       // ~100 bytes (truncated)
    private LocalDateTime accessedAt; // ~16 bytes
}
```

**Space per Entity:**
- **Fixed fields**: 8 + 16 = 24 bytes
- **shortCode**: 16 bytes
- **ipAddress**: 16 bytes
- **userAgent**: 100 bytes
- **referer**: 100 bytes
- **accessedAt**: 16 bytes
- **Total per row**: ~272 bytes

**Database Storage:**
- **1 million logs**: ~272 MB
- **10 million logs**: ~2.72 GB
- **100 million logs**: ~27.2 GB

**3. CachedUrl (Redis)**

```java
public class CachedUrl {
    private String longUrl;        // Variable (average 100 bytes)
    private LocalDateTime expiresAt; // ~16 bytes
}
```

**Space per Cache Entry:**
- **longUrl**: 100 bytes
- **expiresAt**: 16 bytes
- **Redis overhead**: ~50 bytes
- **Total**: ~166 bytes

**Redis Storage:**
- **1 million entries**: ~166 MB
- **10 million entries**: ~1.66 GB
- **100 million entries**: ~16.6 GB

**4. StringBuilder (Base62 Encode)**

```java
StringBuilder sb = new StringBuilder();
while (id > 0) {
    sb.append(ALPHABET.charAt((int) (id % BASE)));
}
```

**Space:**
- **StringBuilder capacity**: O(log₆₂(n))
- **7-character code**: ~14 bytes (Java char = 2 bytes)
- **Total**: O(log₆₂(n))

**5. LinkedHashMap (Response)**

```java
Map<String, Object> response = new LinkedHashMap<>();
response.put("shortCode", m.getShortCode());
response.put("shortUrl", baseUrl + m.getShortCode());
response.put("longUrl", m.getLongUrl());
```

**Space:**
- **4 entries**: ~4 × (key + value + overhead)
- **Total**: ~200 bytes

**6. Thread Pool Queue**

```java
exec.setQueueCapacity(500);
```

**Space:**
- **500 tasks**: ~500 × task object size
- **Task object**: ~100 bytes
- **Total**: ~50 KB

**7. Database Indexes**

**url_mapping indexes:**
- **idx_short_code**: B-Tree, ~n × (key + pointer)
- **idx_expires_at**: B-Tree, ~n × (key + pointer)

**Index Space:**
- **Per index**: ~n × 16 bytes
- **2 indexes**: ~n × 32 bytes
- **1 million rows**: ~32 MB
- **10 million rows**: ~320 MB

**analytics_log indexes:**
- **idx_al_short_code**: B-Tree
- **idx_al_accessed_at**: B-Tree

**Index Space:**
- **Per index**: ~n × 16 bytes
- **2 indexes**: ~n × 32 bytes
- **1 million rows**: ~32 MB
- **10 million rows**: ~320 MB

**Total Storage Estimation:**

**For 10 million URLs and 100 million analytics:**

| Component | Records | Space per Record | Total Space |
|-----------|---------|------------------|-------------|
| url_mapping | 10M | 224 bytes | 2.24 GB |
| url_mapping indexes | 10M | 32 bytes | 320 MB |
| analytics_log | 100M | 272 bytes | 27.2 GB |
| analytics_log indexes | 100M | 32 bytes | 3.2 GB |
| Redis cache | 1M | 166 bytes | 166 MB |
| **Total** | - | - | **~33 GB** |

**Space Optimization Strategies:**

1. **Data Compression**
   - Compress long URLs
   - Use TEXT vs VARCHAR
   - Compress analytics data

2. **Data Archival**
   - Move old analytics to cold storage
   - Archive expired URLs
   - Partition by time

3. **Index Optimization**
   - Remove unused indexes
   - Use covering indexes
   - Composite indexes

4. **Redis Optimization**
   - Reduce TTL
   - Eviction policies
   - Memory optimization

**Interview Tip:** Explain that space complexity affects storage costs and performance. Proper indexing and data archival are critical for large-scale systems.

---

## Concurrency & Threading

### Q24: How do you handle concurrent requests in this system?

**Answer:**

**Concurrency Challenges:**

1. **Concurrent Redirects**
   - Multiple users access same URL simultaneously
   - Cache stampede on hot keys
   - Click count race conditions

2. **Concurrent Shortening**
   - Multiple users create URLs simultaneously
   - Duplicate short code generation
   - ID collision

3. **Concurrent Analytics**
   - Multiple analytics writes simultaneously
   - Click count increments
   - Database lock contention

**Solutions:**

**1. Stateless Service Design**

```java
@Service
@RequiredArgsConstructor
public class UrlShortenerService {
    // All dependencies final
    private final UrlMappingRepository repo;
    private final RedisTemplate<String, Object> redis;
    // No instance mutable state
}
```

**Benefits:**
- Thread-safe by design
- No shared mutable state
- Horizontal scaling ready

**2. Cache Stampede Protection**

```java
Boolean acquired = redis.opsForValue()
    .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds));
```

**Mechanism:**
- Distributed lock via Redis SETNX
- Only one thread refreshes cache
- Others wait and retry

**3. Atomic Database Operations**

```java
@Modifying
@Query("UPDATE UrlMapping u SET u.clickCount = u.clickCount + 1 WHERE u.shortCode = :code")
int incrementClickCount(@Param("code") String shortCode);
```

**Mechanism:**
- Single SQL statement
- Database-level atomicity
- Row-level locking

**4. Transaction Isolation**

```java
@Transactional
public UrlMapping shorten(String longUrl, LocalDateTime expiresAt) {
    // Transaction ensures atomicity
    row = repo.saveAndFlush(row);
    row.setShortCode(encoder.encode(row.getId()));
    return repo.save(row);
}
```

**Mechanism:**
- ACID transactions
- Isolation between concurrent transactions
- Rollback on failure

**5. Async Thread Pool**

```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
public void onUrlAccessed(UrlAccessedEvent event) {
    // Runs on separate thread pool
}
```

**Mechanism:**
- Dedicated thread pool
- Non-blocking for HTTP threads
- Back-pressure handling

**6. Immutable Objects**

```java
@Getter
public class UrlAccessedEvent extends ApplicationEvent {
    private final String shortCode;
    private final String ipAddress;
    // All fields final
}
```

**Benefits:**
- Thread-safe by design
- No synchronization needed
- Safe to share across threads

**Concurrency Scenarios:**

**Scenario 1: 1000 Concurrent Redirects to Same URL**

```
Thread 1: Cache miss → Acquires lock → Queries DB → Populates cache → Releases lock
Thread 2: Cache miss → Lock failed → Spins → Cache hit → Returns
Thread 3: Cache miss → Lock failed → Spins → Cache hit → Returns
...
Thread 1000: Cache hit → Returns immediately
```

**Result:** 1 DB query, 999 cache hits

**Scenario 2: 100 Concurrent URL Creations**

```
Thread 1: INSERT → ID 1 → Base62 "1" → UPDATE
Thread 2: INSERT → ID 2 → Base62 "2" → UPDATE
Thread 3: INSERT → ID 3 → Base62 "3" → UPDATE
...
Thread 100: INSERT → ID 100 → Base62 "1C" → UPDATE
```

**Result:** No collisions, deterministic codes

**Scenario 3: 1000 Concurrent Click Increments**

```
Thread 1: UPDATE click_count = click_count + 1 WHERE short_code = 'abc' (Row lock)
Thread 2: Waits for lock
Thread 3: Waits for lock
...
Thread 1000: Waits for lock
Thread 1: Releases lock → count = 1
Thread 2: Acquires lock → count = 2
Thread 3: Acquires lock → count = 3
...
Thread 1000: Acquires lock → count = 1000
```

**Result:** All increments preserved, accurate count

**Thread Pool Configuration:**

```java
exec.setCorePoolSize(10);           // 10 steady-state threads
exec.setMaxPoolSize(50);             // 50 max threads
exec.setQueueCapacity(500);          // 500 task queue
exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
```

**Behavior:**
- **<10 concurrent tasks**: Use core threads
- **10-550 concurrent tasks**: Queue tasks
- **550-600 concurrent tasks**: Spawn new threads
- **>600 concurrent tasks**: Caller runs task (back-pressure)

**Performance Under Load:**

**100 Concurrent Requests:**
- HTTP threads: 100
- Analytics threads: 10 (core pool)
- Queue: 90 tasks
- Response time: ~2ms (redirects)

**1000 Concurrent Requests:**
- HTTP threads: 1000
- Analytics threads: 50 (max pool)
- Queue: 500 tasks
- Caller runs: 450 tasks
- Response time: ~2ms (redirects), ~10ms (analytics)

**Monitoring Metrics:**

- **Thread pool utilization**: Target <70%
- **Queue size**: Monitor for saturation
- **Lock wait time**: Monitor for contention
- **Transaction duration**: Monitor for long transactions

**Interview Tip:** Explain that concurrency is handled through a combination of stateless design, distributed locks, atomic operations, and proper thread pool configuration.

---

### Q25: Explain the async processing model and thread pool behavior.

**Answer:**

**Async Processing Model:**

**Architecture:**

```
HTTP Request → HTTP Thread → Publish Event → Return Response
                                              ↓
                                      Thread Pool Queue
                                              ↓
                                      Analytics Thread
                                              ↓
                                      Database Write
```

**Code Flow:**

```java
// HTTP Thread (Main)
@GetMapping("/{shortCode}")
public ResponseEntity<Void> redirect(@PathVariable String shortCode) {
    Optional<String> target = service.resolve(shortCode);
    
    // Publish event (non-blocking)
    publisher.publishEvent(new UrlAccessedEvent(...));
    
    // Return immediately
    return new ResponseEntity<>(headers, HttpStatus.FOUND);
}

// Analytics Thread (Async)
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    analyticsLogRepository.save(logRow);
    urlMappingRepository.incrementClickCount(event.getShortCode());
}
```

**Thread Pool Configuration:**

```java
@Bean(name = ANALYTICS_EXECUTOR)
public Executor analyticsExecutor() {
    ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
    exec.setCorePoolSize(10);
    exec.setMaxPoolSize(50);
    exec.setQueueCapacity(500);
    exec.setKeepAliveSeconds(60);
    exec.setThreadNamePrefix("analytics-");
    exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
    exec.setWaitForTasksToCompleteOnShutdown(true);
    exec.setAwaitTerminationSeconds(30);
    exec.initialize();
    return exec;
}
```

**Thread Pool States:**

**State 1: Idle (No Tasks)**
```
Core threads: 10 (alive, waiting)
Max threads: 0 (not created)
Queue: 0 (empty)
```

**State 2: Normal Load (10 concurrent tasks)**
```
Core threads: 10 (busy)
Max threads: 0 (not created)
Queue: 0 (empty)
```

**State 3: Moderate Load (100 concurrent tasks)**
```
Core threads: 10 (busy)
Max threads: 0 (not created)
Queue: 90 (waiting)
```

**State 4: High Load (550 concurrent tasks)**
```
Core threads: 10 (busy)
Max threads: 40 (created, busy)
Queue: 500 (full)
```

**State 5: Overload (600 concurrent tasks)**
```
Core threads: 10 (busy)
Max threads: 50 (busy)
Queue: 500 (full)
Caller runs: 40 (HTTP threads executing tasks)
```

**Thread Lifecycle:**

**1. Core Thread Creation**
```
Application start → Create 10 core threads → Wait for tasks
```

**2. Task Submission**
```
Task arrives → Core thread available? → Yes → Execute immediately
                                    → No → Queue available? → Yes → Queue
                                                         → No → Create new thread (below max)
```

**3. Thread Reuse**
```
Task complete → Thread returns to pool → Wait for next task
```

**4. Thread Termination**
```
Idle > 60 seconds → Thread terminates (below core size)
Application shutdown → Wait 30 seconds → Force shutdown
```

**Back-Pressure Mechanism:**

**CallerRunsPolicy:**
```java
exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
```

**Behavior:**
- Queue full + max threads reached
- Caller thread executes task
- HTTP thread does analytics work
- Slows down request acceptance
- Prevents task loss

**Alternative Policies:**

**AbortPolicy (Default):**
- Throws RejectedExecutionException
- Task lost
- Not suitable for analytics

**DiscardPolicy:**
- Silently discards task
- Analytics lost
- Not suitable

**DiscardOldestPolicy:**
- Discards oldest queued task
- Analytics lost
- Not suitable

**Why CallerRunsPolicy:**
- Analytics never lost
- System degrades gracefully
- Back-pressure signals overload
- Better than silent failure

**Performance Characteristics:**

**Under Normal Load (10 QPS):**
- Core threads: 10
- Queue: 0
- Response time: ~2ms
- Analytics latency: ~10ms

**Under Burst Load (100 QPS):**
- Core threads: 10
- Queue: 90
- Response time: ~2ms
- Analytics latency: ~100ms (queue wait)

**Under Sustained High Load (500 QPS):**
- Core threads: 10
- Max threads: 50
- Queue: 500
- Response time: ~2ms
- Analytics latency: ~1s (queue wait)

**Under Overload (1000 QPS):**
- Core threads: 10
- Max threads: 50
- Queue: 500
- Caller runs: 440
- Response time: ~20ms (HTTP threads doing analytics)
- Analytics latency: ~20ms

**Monitoring:**

**Key Metrics:**
- **Active threads**: Current busy threads
- **Queue size**: Tasks waiting
- **Completed tasks**: Total processed
- **Rejected tasks**: Tasks rejected (should be 0)
- **Task duration**: Average execution time

**Alert Thresholds:**
- **Queue size > 400**: Warning
- **Queue size > 490**: Critical
- **Active threads = max**: Warning
- **Rejected tasks > 0**: Critical

**Tuning Guidelines:**

**Core Pool Size:**
- Match steady-state QPS
- Formula: QPS × task duration
- Example: 10 QPS × 10ms = 0.1 → 1 thread, but use 10 for headroom

**Max Pool Size:**
- Handle burst traffic
- Formula: Core × 5 (typical)
- Example: 10 × 5 = 50

**Queue Capacity:**
- Absorb micro-bursts
- Formula: Max × 10 (typical)
- Example: 50 × 10 = 500

**Interview Tip:** Explain that async processing with proper thread pool configuration is critical for non-blocking operations. CallerRunsPolicy provides back-pressure to prevent system overload.

---

## Database & Caching

### Q26: Explain the database schema design and normalization.

**Answer:**

**Database Schema:**

**Table: url_mapping**

```sql
CREATE TABLE url_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(16) NOT NULL UNIQUE,
    long_url TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    expires_at DATETIME,
    click_count BIGINT NOT NULL DEFAULT 0,
    
    CONSTRAINT uk_short_code UNIQUE (short_code)
);

CREATE INDEX idx_short_code ON url_mapping(short_code);
CREATE INDEX idx_expires_at ON url_mapping(expires_at);
```

**Table: analytics_log**

```sql
CREATE TABLE analytics_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code VARCHAR(16) NOT NULL,
    ip_address VARCHAR(64),
    user_agent VARCHAR(512),
    referer VARCHAR(512),
    accessed_at DATETIME NOT NULL
);

CREATE INDEX idx_al_short_code ON analytics_log(short_code);
CREATE INDEX idx_al_accessed_at ON analytics_log(accessed_at);
```

**Normalization Analysis:**

**First Normal Form (1NF):**
- ✅ All columns atomic
- ✅ No repeating groups
- ✅ Primary key defined

**Second Normal Form (2NF):**
- ✅ No partial dependencies
- ✅ All non-key attributes depend on entire primary key

**Third Normal Form (3NF):**
- ✅ No transitive dependencies
- ✅ All non-key attributes depend only on primary key

**Denormalization Choices:**

**1. click_count in url_mapping**

**Normalized approach:**
```sql
-- url_mapping (without click_count)
CREATE TABLE url_mapping (
    id BIGINT PRIMARY KEY,
    short_code VARCHAR(16) UNIQUE,
    long_url TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    expires_at DATETIME
);

-- click_count (separate table)
CREATE TABLE click_count (
    short_code VARCHAR(16) PRIMARY KEY,
    count BIGINT NOT NULL
);
```

**Denormalized approach (used):**
```sql
-- url_mapping (with click_count)
CREATE TABLE url_mapping (
    ...
    click_count BIGINT NOT NULL DEFAULT 0
);
```

**Why Denormalized:**
- **Performance**: Single table for dashboard queries
- **Simplicity**: No joins needed
- **Accuracy**: Atomic increment easier
- **Trade-off**: Duplicate storage, but worth it

**2. No Foreign Key for analytics_log.short_code**

**Normalized approach:**
```sql
CREATE TABLE analytics_log (
    ...
    short_code VARCHAR(16),
    FOREIGN KEY (short_code) REFERENCES url_mapping(short_code)
);
```

**Denormalized approach (used):**
```sql
CREATE TABLE analytics_log (
    ...
    short_code VARCHAR(16)
    -- No foreign key
);
```

**Why No Foreign Key:**
- **Performance**: No locking overhead
- **Flexibility**: Append-only pattern
- **Decoupling**: Analytics independent of URL lifecycle
- **Trade-off**: No referential integrity, but acceptable

**Data Types Selection:**

**BIGINT for id:**
- Supports up to 9.2 quintillion records
- Sufficient for years of URLs
- Auto-increment efficient

**VARCHAR(16) for short_code:**
- Maximum 7 characters (Base62)
- 16 provides headroom
- Variable length saves space

**TEXT for long_url:**
- URLs can exceed 255 characters
- TEXT supports up to 65,535 bytes
- No length limit issues

**DATETIME for timestamps:**
- Precise to seconds
- Timezone-aware (with configuration)
- Good for range queries

**BIGINT for click_count:**
- Supports up to 9.2 quintillion clicks
- Sufficient for any URL
- Atomic increment supported

**Index Strategy:**

**idx_short_code:**
- **Type**: B-Tree
- **Purpose**: O(log N) lookup for redirects
- **Query**: `WHERE short_code = ?`
- **Selectivity**: High (unique values)

**idx_expires_at:**
- **Type**: B-Tree
- **Purpose**: Range queries for expiration
- **Query**: `WHERE expires_at < NOW()`
- **Selectivity**: Medium (time-based)

**idx_al_short_code:**
- **Type**: B-Tree
- **Purpose**: Analytics queries per URL
- **Query**: `WHERE short_code = ? AND accessed_at > ?`
- **Selectivity**: High (many values)

**idx_al_accessed_at:**
- **Type**: B-Tree
- **Purpose**: Time-based analytics
- **Query**: `WHERE accessed_at > ?`
- **Selectivity**: Medium (time-based)

**Schema Evolution:**

**Future Considerations:**
1. **Partitioning**: Partition by created_at for large tables
2. **Sharding**: Shard by short_code range for horizontal scaling
3. **Archival**: Move old analytics to cold storage
4. **Compression**: Compress long URLs to save space

**Interview Tip:** Explain that normalization is a guideline, not a rule. Denormalization is acceptable when it provides significant performance benefits with acceptable trade-offs.

---

### Q27: Explain the caching strategy and cache invalidation.

**Answer:**

**Caching Strategy:**

**Pattern: Cache-Aside (Lazy Loading)**

```
Application → Check Cache → Hit? → Yes: Return
                              → No: Load from DB → Populate Cache → Return
```

**Implementation:**

```java
public Optional<String> resolve(String shortCode) {
    String cacheKey = CACHE_PREFIX + shortCode;
    
    // 1. Check cache
    Object cached = redis.opsForValue().get(cacheKey);
    if (cached instanceof CachedUrl c) {
        if (isExpired(c.getExpiresAt())) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        return Optional.of(c.getLongUrl());
    }
    
    // 2. Cache miss - load from DB
    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

**Cache Key Design:**

**URL Cache:**
```
Key: url:{shortCode}
Example: url:abc123
```

**Lock Key:**
```
Key: lock:url:{shortCode}
Example: lock:url:abc123
```

**Benefits:**
- Human-readable for debugging
- Namespaced (url:, lock:)
- Consistent pattern

**Cache Payload:**

**CachedUrl DTO:**
```java
public class CachedUrl implements Serializable {
    private String longUrl;
    private LocalDateTime expiresAt;
}
```

**Why DTO:**
- Lightweight (only needed fields)
- Serializable (Redis requirement)
- Expiration validation without DB hit

**TTL Strategy:**

**Configuration:**
```java
@Value("${app.cache.ttl-hours:24}")
private long cacheTtlHours;
```

**TTL: 24 hours**

**Rationale:**
- Balances freshness and performance
- Most URLs accessed within 24 hours
- Automatic expiration
- Prevents stale data

**Cache Invalidation:**

**1. Time-Based Expiration (TTL)**
```java
redis.opsForValue().set(cacheKey, payload, 24, TimeUnit.HOURS);
```
- Automatic expiration
- No manual invalidation needed
- Simple and reliable

**2. Explicit Invalidation**

**On Expiration:**
```java
if (isExpired(c.getExpiresAt())) {
    redis.delete(cacheKey);
    return Optional.empty();
}
```

**On Not Found:**
```java
if (found.isEmpty()) {
    redis.delete(cacheKey);
    return Optional.empty();
}
```

**On Update:**
```java
// Future: Invalidate cache on URL update
redis.delete(CACHE_PREFIX + shortCode);
```

**3. Write-Through (Not Used)**
```java
// Would update cache on every write
public UrlMapping updateUrl(String shortCode, String newLongUrl) {
    UrlMapping updated = repo.update(shortCode, newLongUrl);
    redis.opsForValue().set(CACHE_PREFIX + shortCode, new CachedUrl(...));
    return updated;
}
```
- Not implemented because:
  - URLs rarely updated
  - Cache-aside sufficient
  - Simpler code

**Cache Warming:**

**Current: Lazy Loading**
- Cache populated on first request
- Cold start after restart
- Simple implementation

**Future: Pre-warming**
```java
@Scheduled(fixedRate = 3600000) // Every hour
public void warmCache() {
    List<UrlMapping> popularUrls = repo.findPopularUrls();
    popularUrls.forEach(url -> {
        CachedUrl payload = new CachedUrl(url.getLongUrl(), url.getExpiresAt());
        redis.opsForValue().set(CACHE_PREFIX + url.getShortCode(), payload, 24, TimeUnit.HOURS);
    });
}
```

**Cache Hit Ratio Optimization:**

**Current Strategy:**
- 24-hour TTL
- All URLs cached
- High hit ratio expected

**Optimization Opportunities:**
1. **Increase TTL**: 48-72 hours for stable URLs
2. **Pre-warm popular URLs**: Load on startup
3. **Multi-level cache**: Local cache + Redis
4. **Selective caching**: Cache only frequently accessed URLs

**Cache Stampede Protection:**

**Implementation:**
```java
Boolean acquired = redis.opsForValue()
    .setIfAbsent(lockKey, "1", Duration.ofSeconds(stampedeLockSeconds));
```

**Behavior:**
- First thread acquires lock
- Others wait and retry
- Only one DB query per cache miss

**Cache Monitoring:**

**Key Metrics:**
- **Hit ratio**: Target >90%
- **Miss ratio**: Target <10%
- **Latency**: Target <5ms
- **Memory usage**: Monitor Redis memory
- **Eviction rate**: Monitor cache evictions

**Redis Commands for Monitoring:**
```bash
# Cache stats
INFO stats

# Hit ratio
INFO stats | grep keyspace_hits

# Memory usage
INFO memory

# Key count
DBSIZE
```

**Cache Failure Handling:**

**Redis Down:**
```java
try {
    Object cached = redis.opsForValue().get(cacheKey);
    // ...
} catch (RedisConnectionException e) {
    // Fallback to DB
    return repo.findByShortCode(shortCode).map(UrlMapping::getLongUrl);
}
```

**Cache Corruption:**
```java
if (cached instanceof CachedUrl c) {
    // Type-safe check
} else {
    // Invalid cache, delete and reload
    redis.delete(cacheKey);
    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

**Interview Tip:** Explain that caching strategy balances performance, consistency, and complexity. Cache-aside with TTL is simple and effective for read-heavy workloads.

---

## System Design Scenarios

### Q28: How would you add rate limiting to this system?

**Answer:**

**Rate Limiting Requirements:**

1. **Per-IP rate limiting**: Prevent abuse from single IP
2. **Per-user rate limiting**: If authentication added
3. **Global rate limiting**: Protect overall system
4. **Endpoint-specific**: Different limits for different endpoints

**Rate Limiting Algorithms:**

**1. Fixed Window Counter**

**Implementation:**
```java
@Component
public class RateLimiter {
    
    private final RedisTemplate<String, Long> redis;
    
    public boolean allowRequest(String key, int limit, int windowSeconds) {
        String redisKey = "rate_limit:" + key;
        
        // Increment counter
        Long count = redis.opsForValue().increment(redisKey);
        
        if (count == 1) {
            // Set expiration on first request
            redis.expire(redisKey, windowSeconds, TimeUnit.SECONDS);
        }
        
        return count <= limit;
    }
}
```

**Usage:**
```java
@GetMapping("/{shortCode}")
public ResponseEntity<Void> redirect(@PathVariable String shortCode,
                                     HttpServletRequest request) {
    String ip = clientIp(request);
    if (!rateLimiter.allowRequest("redirect:" + ip, 100, 60)) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
    }
    // ... rest of logic
}
```

**Pros:**
- Simple implementation
- Low memory usage
- Fast (O(1))

**Cons:**
- Boundary issues (burst at window edge)
- Not smooth

**2. Sliding Window Log**

**Implementation:**
```java
public boolean allowRequest(String key, int limit, int windowSeconds) {
    String redisKey = "rate_limit_log:" + key;
    long now = System.currentTimeMillis();
    long windowStart = now - (windowSeconds * 1000L);
    
    // Remove old entries
    redis.opsForZSet().removeRangeByScore(redisKey, 0, windowStart);
    
    // Add current request
    redis.opsForZSet().add(redisKey, now, now);
    
    // Count requests in window
    Long count = redis.opsForZSet().count(redisKey, windowStart, now);
    
    // Set expiration
    redis.expire(redisKey, windowSeconds + 1, TimeUnit.SECONDS);
    
    return count <= limit;
}
```

**Pros:**
- Accurate rate limiting
- Smooth distribution
- No boundary issues

**Cons:**
- Higher memory usage
- More complex

**3. Token Bucket (Recommended)**

**Implementation:**
```java
@Component
public class TokenBucketRateLimiter {
    
    private final RedisTemplate<String, String> redis;
    
    public boolean allowRequest(String key, int capacity, int refillRate) {
        String redisKey = "token_bucket:" + key;
        
        // Lua script for atomic operation
        String script = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refillRate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            
            local bucket = redis.call('HMGET', key, 'tokens', 'last_refill')
            local tokens = tonumber(bucket[1]) or capacity
            local lastRefill = tonumber(bucket[2]) or now
            
            -- Refill tokens
            local elapsed = now - lastRefill
            local newTokens = math.min(capacity, tokens + (elapsed * refillRate / 1000))
            
            -- Consume token
            if newTokens >= 1 then
                newTokens = newTokens - 1
                redis.call('HMSET', key, 'tokens', newTokens, 'last_refill', now)
                redis.call('PEXPIRE', key, 60000)
                return 1
            else
                redis.call('HMSET', key, 'tokens', newTokens, 'last_refill', now)
                redis.call('PEXPIRE', key, 60000)
                return 0
            end
        """;
        
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(script, Long.class);
        Long result = redis.execute(redisScript, 
                                   Collections.singletonList(redisKey),
                                   capacity, refillRate, System.currentTimeMillis());
        
        return result == 1;
    }
}
```

**Usage:**
```java
// 100 tokens, refill 10 tokens per second
if (!rateLimiter.allowRequest("redirect:" + ip, 100, 10)) {
    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
}
```

**Pros:**
- Smooth rate limiting
- Handles bursts
- Flexible configuration

**Cons:**
- More complex
- Requires Lua script

**Rate Limiting Strategy:**

**Per-IP Limits:**
- Redirect: 100 requests/minute
- Shorten: 10 requests/minute
- Analytics: 1000 requests/minute

**Global Limits:**
- Redirect: 10,000 requests/second
- Shorten: 1,000 requests/second
- Analytics: 5,000 requests/second

**Implementation:**

**Filter:**
```java
@Component
public class RateLimitFilter implements Filter {
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String ip = clientIp(httpRequest);
        String endpoint = httpRequest.getRequestURI();
        
        if (!rateLimiter.allowRequest(ip + ":" + endpoint, getLimit(endpoint), 60)) {
            ((HttpServletResponse) response).setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            return;
        }
        
        chain.doFilter(request, response);
    }
}
```

**Response Headers:**
```java
response.setHeader("X-RateLimit-Limit", "100");
response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
response.setHeader("X-RateLimit-Reset", String.valueOf(resetTime));
```

**Monitoring:**
- Track rate limit violations
- Identify abusive IPs
- Adjust limits based on traffic

**Interview Tip:** Explain that rate limiting is essential for protecting systems from abuse. Token bucket provides the best balance of accuracy and flexibility.

---

### Q29: How would you add authentication and authorization?

**Answer:**

**Authentication Requirements:**

1. **User registration**: Sign up new users
2. **User login**: Authenticate users
3. **Token-based auth**: JWT for API access
4. **Session management**: Refresh tokens

**Authorization Requirements:**

1. **Role-based access**: Admin, User, Guest
2. **Resource ownership**: Users can only manage their URLs
3. **Rate limiting by tier**: Different limits for different plans

**Implementation:**

**1. Add User Entity**

```java
@Entity
@Table(name = "users")
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "email", nullable = false, unique = true)
    private String email;
    
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    
    @Column(name = "role", nullable = false)
    private String role; // ADMIN, USER, GUEST
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "tier", nullable = false)
    private String tier; // FREE, PRO, ENTERPRISE
}
```

**2. Add Security Configuration**

```java
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    
    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/{shortCode}").permitAll() // Public redirects
                .requestMatchers("/api/urls/**").authenticated()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .sessionManagement(sess -> sess
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
}
```

**3. JWT Implementation**

```java
@Service
@RequiredArgsConstructor
public class JwtService {
    
    private final JwtProperties jwtProperties;
    
    public String generateToken(UserDetails userDetails) {
        return Jwts.builder()
            .setSubject(userDetails.getUsername())
            .setIssuedAt(new Date())
            .setExpiration(new Date(System.currentTimeMillis() + jwtProperties.getExpiration()))
            .signWith(getSignInKey(), SignatureAlgorithm.HS256)
            .compact();
    }
    
    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtProperties.getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }
    
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }
}
```

**4. Authentication Controller**

```java
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthenticationService authenticationService;
    
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authenticationService.register(request));
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> authenticate(@RequestBody AuthRequest request) {
        return ResponseEntity.ok(authenticationService.authenticate(request));
    }
}
```

**5. Modify URL Mapping for Ownership**

```java
@Entity
public class UrlMapping {
    // ... existing fields
    
    @Column(name = "user_id")
    private Long userId; // Owner of the URL
    
    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = true;
}
```

**6. Authorization in Service**

```java
@Service
@RequiredArgsConstructor
public class UrlShortenerService {
    
    @Transactional
    public UrlMapping shorten(String longUrl, LocalDateTime expiresAt, Long userId) {
        UrlMapping row = UrlMapping.builder()
            .longUrl(longUrl)
            .expiresAt(expiresAt)
            .userId(userId) // Set owner
            .clickCount(0L)
            .shortCode("__pending__")
            .build();
        // ... rest of logic
    }
    
    public Optional<String> resolve(String shortCode, Long userId) {
        Optional<UrlMapping> found = repo.findByShortCode(shortCode);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        
        UrlMapping m = found.get();
        
        // Check if private and not owner
        if (!m.getIsPublic() && !m.getUserId().equals(userId)) {
            return Optional.empty(); // Unauthorized
        }
        
        // ... rest of logic
    }
}
```

**7. Role-Based Access Control**

```java
@GetMapping("/api/admin/stats")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Map<String, Object>> getStats() {
    // Admin-only endpoint
}

@GetMapping("/api/urls/my")
@PreAuthorize("hasRole('USER')")
public ResponseEntity<List<UrlMapping>> getMyUrls() {
    // User-only endpoint
}
```

**8. Tier-Based Rate Limiting**

```java
public int getRateLimit(String tier) {
    return switch (tier) {
        case "FREE" -> 100;
        case "PRO" -> 1000;
        case "ENTERPRISE" -> 10000;
        default -> 100;
    };
}

// In rate limiter
int limit = getRateLimit(user.getTier());
if (!rateLimiter.allowRequest("shorten:" + userId, limit, 60)) {
    throw new RateLimitExceededException();
}
```

**Security Best Practices:**

1. **Password Hashing**
```java
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

2. **JWT Secret Management**
- Use environment variables
- Rotate secrets periodically
- Use strong secrets (256+ bits)

3. **HTTPS Only**
- Enforce HTTPS in production
- Use secure cookies
- HSTS headers

4. **Input Validation**
- Validate all inputs
- Sanitize user data
- Prevent injection attacks

5. **CORS Configuration**
```java
@Configuration
public class CorsConfig {
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.asList("https://yourdomain.com"));
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE"));
        config.setAllowedHeaders(Arrays.asList("*"));
        config.setAllowCredentials(true);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
```

**Interview Tip:** Explain that authentication and authorization are critical for multi-user systems. JWT with role-based access provides a scalable, stateless solution.

---

### Q30: How would you implement analytics dashboard?

**Answer:**

**Analytics Dashboard Requirements:**

1. **Real-time metrics**: Click count, active URLs
2. **Historical data**: Trends over time
3. **Per-URL analytics**: Detailed stats per URL
4. **Geographic data**: User locations
5. **Device analytics**: Browser, OS, device

**Implementation:**

**1. Enhanced Analytics Entity**

```java
@Entity
@Table(name = "analytics_log")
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
    
    // New fields for enhanced analytics
    @Column(name = "country", length = 2)
    private String country; // ISO country code
    
    @Column(name = "city", length = 100)
    private String city;
    
    @Column(name = "browser", length = 50)
    private String browser;
    
    @Column(name = "os", length = 50)
    private String os;
    
    @Column(name = "device", length = 50)
    private String device; // mobile, desktop, tablet
}
```

**2. Analytics Repository**

```java
@Repository
public interface AnalyticsLogRepository extends JpaRepository<AnalyticsLog, Long> {
    
    // Clicks per URL
    @Query("SELECT COUNT(a) FROM AnalyticsLog a WHERE a.shortCode = :shortCode")
    Long countByShortCode(@Param("shortCode") String shortCode);
    
    // Clicks over time
    @Query("SELECT DATE(a.accessedAt), COUNT(a) FROM AnalyticsLog a " +
           "WHERE a.shortCode = :shortCode AND a.accessedAt >= :startDate " +
           "GROUP BY DATE(a.accessedAt)")
    List<Object[]> countByShortCodeAndDate(@Param("shortCode") String shortCode,
                                          @Param("startDate") LocalDateTime startDate);
    
    // Top countries
    @Query("SELECT a.country, COUNT(a) FROM AnalyticsLog a " +
           "WHERE a.shortCode = :shortCode " +
           "GROUP BY a.country ORDER BY COUNT(a) DESC")
    List<Object[]> countByCountry(@Param("shortCode") String shortCode);
    
    // Device breakdown
    @Query("SELECT a.device, COUNT(a) FROM AnalyticsLog a " +
           "WHERE a.shortCode = :shortCode " +
           "GROUP BY a.device")
    List<Object[]> countByDevice(@Param("shortCode") String shortCode);
}
```

**3. Analytics Service**

```java
@Service
@RequiredArgsConstructor
public class AnalyticsService {
    
    private final AnalyticsLogRepository analyticsLogRepository;
    private final UrlMappingRepository urlMappingRepository;
    
    public AnalyticsDashboard getDashboard(String shortCode) {
        Long totalClicks = analyticsLogRepository.countByShortCode(shortCode);
        List<Object[]> clicksOverTime = analyticsLogRepository
            .countByShortCodeAndDate(shortCode, LocalDateTime.now().minusDays(30));
        List<Object[]> topCountries = analyticsLogRepository.countByCountry(shortCode);
        List<Object[]> deviceBreakdown = analyticsLogRepository.countByDevice(shortCode);
        
        return AnalyticsDashboard.builder()
            .totalClicks(totalClicks)
            .clicksOverTime(convertToTimeSeries(clicksOverTime))
            .topCountries(convertToCountryMap(topCountries))
            .deviceBreakdown(convertToDeviceMap(deviceBreakdown))
            .build();
    }
    
    public GlobalStats getGlobalStats() {
        Long totalUrls = urlMappingRepository.count();
        Long totalClicks = analyticsLogRepository.count();
        Long activeUrls = urlMappingRepository.countActiveUrls();
        
        return GlobalStats.builder()
            .totalUrls(totalUrls)
            .totalClicks(totalClicks)
            .activeUrls(activeUrls)
            .build();
    }
}
```

**4. Analytics Controller**

```java
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    
    private final AnalyticsService analyticsService;
    
    @GetMapping("/dashboard/{shortCode}")
    public ResponseEntity<AnalyticsDashboard> getDashboard(@PathVariable String shortCode) {
        return ResponseEntity.ok(analyticsService.getDashboard(shortCode));
    }
    
    @GetMapping("/global")
    public ResponseEntity<GlobalStats> getGlobalStats() {
        return ResponseEntity.ok(analyticsService.getGlobalStats());
    }
}
```

**5. Geo-IP Lookup**

```java
@Component
public class GeoIpService {
    
    public GeoLocation getLocation(String ipAddress) {
        // Use MaxMind GeoIP2 or similar service
        // Returns country, city, etc.
        return geoIpDatabase.lookup(ipAddress);
    }
}

// In AnalyticsEventListener
@Async
@EventListener
public void onUrlAccessed(UrlAccessedEvent event) {
    GeoLocation location = geoIpService.getLocation(event.getIpAddress());
    
    AnalyticsLog logRow = AnalyticsLog.builder()
        .shortCode(event.getShortCode())
        .ipAddress(event.getIpAddress())
        .country(location.getCountry())
        .city(location.getCity())
        .userAgent(parseUserAgent(event.getUserAgent()))
        .accessedAt(event.getAccessedAt())
        .build();
    
    analyticsLogRepository.save(logRow);
}
```

**6. User Agent Parsing**

```java
@Component
public class UserAgentParser {
    
    public UserAgentInfo parse(String userAgent) {
        // Use UAParser or similar library
        Parser parser = new Parser();
        Client client = parser.parse(userAgent);
        
        return UserAgentInfo.builder()
            .browser(client.userAgent.family)
            .os(client.os.family)
            .device(client.device.family)
            .build();
    }
}
```

**7. Caching for Analytics**

```java
@Cacheable(value = "analytics", key = "#shortCode")
public AnalyticsDashboard getDashboard(String shortCode) {
    // Cache expensive analytics queries
}
```

**8. Real-time Analytics with WebSocket**

```java
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(analyticsHandler, "/ws/analytics")
                .setAllowedOrigins("*");
    }
}

@Component
public class AnalyticsHandler extends TextWebSocketHandler {
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // Send real-time updates
    }
    
    public void broadcastUpdate(String shortCode, Long clickCount) {
        // Broadcast to all connected clients
    }
}
```

**9. Dashboard Frontend (React)**

```typescript
function AnalyticsDashboard({ shortCode }: { shortCode: string }) {
  const [data, setData] = useState<AnalyticsDashboard | null>(null);
  
  useEffect(() => {
    fetch(`/api/analytics/dashboard/${shortCode}`)
      .then(res => res.json())
      .then(setData);
  }, [shortCode]);
  
  return (
    <div>
      <h2>Analytics for {shortCode}</h2>
      <p>Total Clicks: {data?.totalClicks}</p>
      <ClicksChart data={data?.clicksOverTime} />
      <CountryMap data={data?.topCountries} />
      <DeviceChart data={data?.deviceBreakdown} />
    </div>
  );
}
```

**Performance Optimization:**

1. **Materialized Views**
```sql
CREATE MATERIALIZED VIEW daily_clicks AS
SELECT short_code, DATE(accessed_at) as date, COUNT(*) as clicks
FROM analytics_log
GROUP BY short_code, DATE(accessed_at);

REFRESH MATERIALIZED VIEW daily_clicks;
```

2. **Time-Series Database**
- Consider InfluxDB or TimescaleDB
- Optimized for time-series queries
- Better performance for analytics

3. **Pre-aggregation**
- Aggregate data periodically
- Store aggregated results
- Query pre-aggregated data

4. **Sampling**
- Sample high-volume data
- Use statistical methods
- Balance accuracy and performance

**Interview Tip:** Explain that analytics dashboards require careful data modeling and query optimization. Pre-aggregation and caching are essential for performance.

---

## Project-Specific Questions

### Q31: Walk me through the URL shortening flow end-to-end.

**Answer:**

**End-to-End Flow:**

**1. User Action**

```
User enters long URL in frontend
https://example.com/very/long/path/to/resource
```

**2. Frontend Request**

```typescript
// React component
async function handleSubmit(e: React.FormEvent) {
    const res = await fetch(`${API_BASE}/api/urls`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ longUrl }),
    });
    const data = await res.json();
    setResult(data);
}
```

**HTTP Request:**
```http
POST /api/urls HTTP/1.1
Host: localhost:8088
Content-Type: application/json

{
  "longUrl": "https://example.com/very/long/path/to/resource",
  "expiresAt": "2025-12-31T23:59:59"
}
```

**3. Controller Layer**

```java
@PostMapping("/api/urls")
public ResponseEntity<Map<String, Object>> create(@RequestBody CreateRequest body) {
    // 1. Call service
    UrlMapping m = service.shorten(body.longUrl(), body.expiresAt());
    
    // 2. Build response
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("shortCode", m.getShortCode());
    response.put("shortUrl", baseUrl + m.getShortCode());
    response.put("longUrl", m.getLongUrl());
    response.put("expiresAt", m.getExpiresAt());
    
    // 3. Return response
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
```

**4. Service Layer**

```java
@Transactional
public void shorten(String longUrl, LocalDateTime expiresAt) {
    // Step 1: Create entity with pending short code
    UrlMapping row = UrlMapping.builder()
        .longUrl(longUrl)
        .expiresAt(expiresAt)
        .clickCount(0L)
        .shortCode("__pending__")
        .build();
    
    // Step 2: Save to get auto-generated ID
    row = repo.saveAndFlush(row);
    // SQL: INSERT INTO url_mapping (long_url, expires_at, click_count, short_code)
    //      VALUES (?, ?, ?, '__pending__')
    // Returns: id = 12345
    
    // Step 3: Encode ID to Base62
    String shortCode = encoder.encode(row.getId());
    // Base62.encode(12345) = "d7C"
    
    // Step 4: Update entity with short code
    row.setShortCode(shortCode);
    
    // Step 5: Save updated entity
    return repo.save(row);
    // SQL: UPDATE url_mapping SET short_code = 'd7C' WHERE id = 12345
}
```

**5. Base62 Encoding**

```java
public String encode(long id) {
    // id = 12345
    StringBuilder sb = new StringBuilder();
    
    while (id > 0) {
        sb.append(ALPHABET.charAt((int) (id % 62)));
        id /= 62;
    }
    
    return sb.reverse().toString();
}
// Process:
// 12345 % 62 = 5 → '5'
// 12345 / 62 = 199
// 199 % 62 = 13 → 'd'
// 199 / 62 = 3
// 3 % 62 = 3 → '3'
// 3 / 62 = 0
// Result: "35d" → Reverse: "d35"
```

**6. Database Transaction**

```sql
BEGIN TRANSACTION;

INSERT INTO url_mapping (long_url, expires_at, click_count, short_code, created_at)
VALUES ('https://example.com/...', '2025-12-31 23:59:59', 0, '__pending__', NOW());

-- Returns: id = 12345

UPDATE url_mapping SET short_code = 'd35' WHERE id = 12345;

COMMIT;
```

**7. Response**

```json
HTTP/1.1 201 Created
Content-Type: application/json

{
  "shortCode": "d35",
  "shortUrl": "http://localhost:8088/d35",
  "longUrl": "https://example.com/very/long/path/to/resource",
  "expiresAt": "2025-12-31T23:59:59"
}
```

**8. Frontend Display**

```typescript
{result && shortUrl && (
  <div className="result">
    <p>Short URL: {shortUrl}</p>
    <p>Code: {result.shortCode}</p>
  </div>
)}
```

**Total Time:**
- Frontend: ~1ms
- Network: ~10ms
- Controller: ~1ms
- Service: ~20ms (DB operations)
- Base62 encode: <1ms
- Total: ~32ms

**Error Handling:**

**Invalid URL:**
```java
// Validation
if (!isValidUrl(longUrl)) {
    throw new InvalidUrlException();
}
```

**Database Error:**
```java
@Transactional
public UrlMapping shorten(...) {
    try {
        // DB operations
    } catch (DataAccessException e) {
        throw new ServiceException("Failed to create short URL", e);
    }
}
```

**Duplicate Short Code:**
```java
// Handled by unique constraint
// Returns 409 Conflict
```

**Interview Tip:** Explain the flow step-by-step, highlighting the two-phase database operation (insert for ID, update for short code) and why it's transactional.

---

### Q32: Walk me through the URL resolution flow end-to-end.

**Answer:**

**End-to-End Flow:**

**Scenario 1: Cache Hit**

**1. User Action**

```
User clicks or navigates to: http://localhost:8088/d35
```

**2. HTTP Request**

```http
GET /d35 HTTP/1.1
Host: localhost:8088
User-Agent: Mozilla/5.0...
Referer: https://twitter.com
```

**3. Controller Layer**

```java
@GetMapping("/{shortCode:[A-Za-z0-9]{1,16}}")
public ResponseEntity<Void> redirect(@PathVariable String shortCode,
                                     HttpServletRequest request) {
    // 1. Resolve short code
    Optional<String> target = service.resolve(shortCode);
    
    // 2. Handle not found
    if (target.isEmpty()) {
        return ResponseEntity.status(HttpStatus.GONE).build();
    }
    
    // 3. Publish analytics event
    publisher.publishEvent(new UrlAccessedEvent(
        this,
        shortCode,
        clientIp(request),
        request.getHeader(HttpHeaders.USER_AGENT),
        request.getHeader(HttpHeaders.REFERER),
        LocalDateTime.now()
    ));
    
    // 4. Build redirect response
    HttpHeaders headers = new HttpHeaders();
    headers.setLocation(URI.create(target.get()));
    return new ResponseEntity<>(headers, HttpStatus.FOUND);
}
```

**4. Service Layer (Cache Hit)**

```java
public Optional<String> resolve(String shortCode) {
    String cacheKey = CACHE_PREFIX + shortCode; // "url:d35"
    
    // 1. Check Redis cache
    Object cached = redis.opsForValue().get(cacheKey);
    
    // 2. Cache hit
    if (cached instanceof CachedUrl c) {
        // 3. Check expiration
        if (isExpired(c.getExpiresAt())) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        // 4. Return cached URL
        return Optional.of(c.getLongUrl());
    }
    
    // 5. Cache miss - load from DB
    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

**Redis Operation:**
```bash
GET url:d35
# Returns: CachedUrl {longUrl: "https://example.com/...", expiresAt: "2025-12-31"}
```

**5. Event Publishing**

```java
publisher.publishEvent(new UrlAccessedEvent(
    this,
    "d35",
    "192.168.1.100",
    "Mozilla/5.0...",
    "https://twitter.com",
    LocalDateTime.now()
));
```

**6. Async Analytics Processing**

```java
@Async(AsyncConfig.ANALYTICS_EXECUTOR)
@EventListener
@Transactional
public void onUrlAccessed(UrlAccessedEvent event) {
    // Runs on analytics thread pool
    
    // 1. Save analytics log
    AnalyticsLog logRow = AnalyticsLog.builder()
        .shortCode(event.getShortCode())
        .ipAddress(event.getIpAddress())
        .userAgent(truncate(event.getUserAgent(), 512))
        .referer(truncate(event.getReferer(), 512))
        .accessedAt(event.getAccessedAt())
        .build();
    analyticsLogRepository.save(logRow);
    
    // 2. Increment click count
    urlMappingRepository.incrementClickCount(event.getShortCode());
}
```

**7. HTTP Response**

```http
HTTP/1.1 302 Found
Location: https://example.com/very/long/path/to/resource
```

**8. Browser Redirect**

```
Browser follows Location header
Navigates to: https://example.com/very/long/path/to/resource
```

**Total Time:**
- Redis GET: ~1ms
- Expiration check: <1ms
- Event publish: <1ms
- Response building: <1ms
- Total: ~3ms

**Scenario 2: Cache Miss**

**1. Service Layer (Cache Miss)**

```java
public Optional<String> resolve(String shortCode) {
    String cacheKey = CACHE_PREFIX + shortCode;
    
    // 1. Check cache
    Object cached = redis.opsForValue().get(cacheKey);
    if (cached != null) {
        // ... handle cache hit
    }
    
    // 2. Cache miss - load from DB with stampede protection
    return loadFromDbWithStampedeLock(shortCode, cacheKey);
}
```

**2. Stampede Protection**

```java
private Optional<String> loadFromDbWithStampedeLock(String shortCode, String cacheKey) {
    String lockKey = LOCK_PREFIX + shortCode; // "lock:url:d35"
    
    // 1. Try to acquire lock
    Boolean acquired = redis.opsForValue()
        .setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
    
    if (Boolean.FALSE.equals(acquired)) {
        // 2. Lock failed - spin and retry cache
        for (int i = 0; i < 20; i++) {
            Thread.sleep(25);
            Object c = redis.opsForValue().get(cacheKey);
            if (c instanceof CachedUrl cu && !isExpired(cu.getExpiresAt())) {
                return Optional.of(cu.getLongUrl());
            }
        }
        // 3. Spin failed - fall through to DB
    }
    
    try {
        // 4. Query database
        Optional<UrlMapping> found = repo.findByShortCode(shortCode);
        if (found.isEmpty()) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        
        UrlMapping m = found.get();
        
        // 5. Check expiration
        if (isExpired(m.getExpiresAt())) {
            redis.delete(cacheKey);
            return Optional.empty();
        }
        
        // 6. Populate cache
        CachedUrl payload = new CachedUrl(m.getLongUrl(), m.getExpiresAt());
        redis.opsForValue().set(cacheKey, payload, 24, TimeUnit.HOURS);
        
        return Optional.of(m.getLongUrl());
    } finally {
        // 7. Release lock
        if (Boolean.TRUE.equals(acquired)) {
            redis.delete(lockKey);
        }
    }
}
```

**Redis Operations:**
```bash
# Try to acquire lock
SETNX lock:url:d35 "1" EX 5
# Returns: 1 (success) or 0 (already locked)

# Query database
SELECT * FROM url_mapping WHERE short_code = 'd35';
# Returns: UrlMapping

# Populate cache
SET url:d35 '{"longUrl":"...","expiresAt":"..."}' EX 86400

# Release lock
DEL lock:url:d35
```

**Database Query:**
```sql
SELECT * FROM url_mapping 
WHERE short_code = 'd35' 
  AND (expires_at IS NULL OR expires_at > NOW());
```

**Total Time:**
- Redis SETNX: ~1ms
- DB query: ~5-10ms (indexed)
- Redis SET: ~1ms
- Redis DEL: ~1ms
- Total: ~8-13ms

**Scenario 3: Expired URL**

**1. Cache Check**

```java
if (cached instanceof CachedUrl c) {
    if (isExpired(c.getExpiresAt())) {
        redis.delete(cacheKey);
        return Optional.empty();
    }
}
```

**2. Response**

```http
HTTP/1.1 410 Gone
```

**Interview Tip:** Explain the three scenarios (cache hit, cache miss, expired) and how each is handled. Emphasize the performance difference between cache hit (3ms) and cache miss (10ms).

---

## Behavioral Questions

### Q33: Tell me about a challenging technical problem you solved in this project.

**Answer:**

**Challenge: Cache Stampede Problem**

**Context:**
During load testing, I discovered that when a popular URL's cache entry expired, hundreds of concurrent requests would simultaneously miss the cache and hit the database, causing a thundering herd effect that overwhelmed the database and increased latency from 10ms to over 500ms.

**Problem:**
```
Time T0: Cache expires for popular URL
Time T1: 1000 concurrent requests arrive
Time T2: All 1000 miss cache
Time T3: All 1000 query database
Time T4: Database overwhelmed
Time T5: Latency spikes to 500ms+
```

**Solution:**
I implemented a distributed lock mechanism using Redis SETNX (set if not exists) to ensure only one thread refreshes the cache while others wait and retry.

**Implementation:**
```java
private Optional<String> loadFromDbWithStampedeLock(String shortCode, String cacheKey) {
    String lockKey = LOCK_PREFIX + shortCode;
    
    // Try to acquire lock
    Boolean acquired = redis.opsForValue()
        .setIfAbsent(lockKey, "1", Duration.ofSeconds(5));
    
    if (Boolean.FALSE.equals(acquired)) {
        // Spin and retry cache
        for (int i = 0; i < 20; i++) {
            Thread.sleep(25);
            Object c = redis.opsForValue().get(cacheKey);
            if (c instanceof CachedUrl cu && !isExpired(cu.getExpiresAt())) {
                return Optional.of(cu.getLongUrl());
            }
        }
    }
    
    try {
        // Only one thread reaches here
        Optional<UrlMapping> found = repo.findByShortCode(shortCode);
        // ... populate cache
    } finally {
        if (Boolean.TRUE.equals(acquired)) {
            redis.delete(lockKey);
        }
    }
}
```

**Results:**
- Database queries reduced from 1000 to 1 per cache expiration
- Latency reduced from 500ms to 10ms
- System remained stable under load

**What I Learned:**
- Cache stampede is a common problem in read-heavy systems
- Distributed locks provide effective protection
- Monitoring is crucial to identify such issues

**Interview Tip:** Use STAR method (Situation, Task, Action, Result) and focus on the technical challenge, your solution, and the measurable impact.

---

### Q34: How do you approach code reviews for this project?

**Answer:**

**Code Review Criteria:**

**1. Functionality**
- Does the code solve the intended problem?
- Are edge cases handled?
- Is error handling appropriate?

**2. Performance**
- Are algorithms optimal?
- Are database queries indexed?
- Is caching used appropriately?

**3. Readability**
- Is the code self-documenting?
- Are variable names meaningful?
- Is complex logic explained?

**4. Maintainability**
- Is the code modular?
- Are dependencies minimal?
- Is it testable?

**5. Security**
- Are inputs validated?
- Are secrets protected?
- Are SQL injections prevented?

**Review Process:**

**1. Self-Review**
- Review own code before submitting
- Run tests and linting
- Check for obvious issues

**2. Peer Review**
- At least one reviewer required
- Focus on critical issues first
- Provide constructive feedback

**3. Checklist**
- [ ] Tests added/updated
- [ ] Documentation updated
- [ ] No TODOs left
- [ ] Performance considered
- [ ] Security reviewed

**Example Feedback:**

**Good:**
```
Great implementation of cache stampede protection! 
Consider adding metrics to track lock acquisition time 
for monitoring. Also, the spin count of 20 might be 
too high for some scenarios - consider making it configurable.
```

**Bad:**
```
This looks wrong. Fix it.
```

**Interview Tip:** Explain that code reviews are about improving code quality and sharing knowledge, not about criticizing. Focus on constructive feedback and continuous improvement.

---

### Q35: How do you prioritize features for this project?

**Answer:**

**Prioritization Framework:**

**1. Impact vs Effort Matrix**

```
High Impact, Low Effort: Do first (Quick wins)
High Impact, High Effort: Plan carefully (Major projects)
Low Impact, Low Effort: Fill in (Backlog items)
Low Impact, High Effort: Avoid (Waste of time)
```

**2. MoSCoW Method**

- **Must Have**: Critical for MVP
- **Should Have**: Important but not critical
- **Could Have**: Nice to have
- **Won't Have**: Out of scope

**3. Kano Model**

- **Basic Needs**: Expected features (URL shortening)
- **Performance Needs**: More is better (Faster redirects)
- **Exciters**: Delightful features (Analytics dashboard)

**Example Prioritization:**

**Must Have (MVP):**
- URL shortening
- URL resolution
- Basic persistence

**Should Have (V1):**
- Redis caching
- Expiration
- Basic analytics

**Could Have (V2):**
- User accounts
- Custom short codes
- Analytics dashboard

**Won't Have (Out of scope):**
- URL preview
- QR code generation
- Social sharing

**Decision Factors:**

1. **User Value**: Does it solve a real problem?
2. **Business Value**: Does it drive growth?
3. **Technical Debt**: Does it improve maintainability?
4. **Effort**: How much work is required?
5. **Risk**: What could go wrong?

**Interview Tip:** Explain that prioritization is about delivering value incrementally. Start with must-haves, iterate based on feedback, and avoid scope creep.

---

## Summary

### Key Takeaways for SDE 2 Interview:

**Technical Depth:**
- Deep understanding of Spring Boot ecosystem
- Solid grasp of system design principles
- Strong algorithm and data structure knowledge
- Experience with caching and concurrency

**Problem Solving:**
- Ability to identify and solve complex problems
- Experience with performance optimization
- Understanding of trade-offs
- Practical experience with scaling

**Communication:**
- Clear explanation of technical decisions
- Ability to justify design choices
- Experience with code reviews
- Collaborative approach

**Project Experience:**
- End-to-end ownership
- Production experience
- Monitoring and debugging
- Continuous improvement

**Preparation Tips:**
1. Review the codebase thoroughly
2. Practice explaining design decisions
3. Be prepared to discuss alternatives
4. Have real examples of challenges
5. Understand the "why" behind choices

**Good Luck!**
