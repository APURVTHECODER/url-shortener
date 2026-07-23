package com.fintech.urls;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Application entry point.
 *
 * {@code @EnableAsync} activates Spring's proxy-based asynchronous execution
 * so that {@code @Async} methods (e.g. our analytics event listener) run on
 * a dedicated {@link org.springframework.core.task.TaskExecutor} instead of
 * blocking the HTTP request thread.
 */
@EnableAsync
@SpringBootApplication
public class UrlShortenerApplication {
    public static void main(String[] args) {
        SpringApplication.run(UrlShortenerApplication.class, args);
    }
}
