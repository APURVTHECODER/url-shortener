package com.fintech.urls.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * Configures the dedicated executor that backs {@code @Async} analytics writes.
 *
 * <p>Sizing rationale (defended in ARCHITECTURE_DEFENSE.md):
 * <ul>
 *   <li>corePoolSize=10 — matches steady-state redirect QPS baseline.</li>
 *   <li>maxPoolSize=50 — headroom for traffic bursts.</li>
 *   <li>queueCapacity=500 — absorbs micro-bursts without spawning threads.</li>
 *   <li>{@code CallerRunsPolicy} — back-pressure: if the pool is saturated the
 *       calling (HTTP) thread executes the task. Analytics degrade before we
 *       ever drop them silently.</li>
 * </ul>
 */
@Slf4j
@Configuration //marks this class as a Spring configuration class, allowing it to define beans and customize the application context
public class AsyncConfig implements AsyncConfigurer {

    public static final String ANALYTICS_EXECUTOR = "analyticsExecutor";

    @Bean(name = ANALYTICS_EXECUTOR)
    public Executor analyticsExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(10);
        exec.setMaxPoolSize(50);
        exec.setQueueCapacity(500);
        exec.setKeepAliveSeconds(60);
        exec.setThreadNamePrefix("analytics-");
        // Back-pressure: run on caller thread if queue+pool are saturated.
        exec.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        exec.setWaitForTasksToCompleteOnShutdown(true);
        exec.setAwaitTerminationSeconds(30);
        exec.initialize();
        return exec;
    }

    @Override
    public Executor getAsyncExecutor() {
        return analyticsExecutor();
    }

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) ->
                log.error("Async failure in {} args={}", method.getName(), params, ex);
    }
}
