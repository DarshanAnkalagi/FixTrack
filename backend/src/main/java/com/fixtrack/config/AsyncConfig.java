package com.fixtrack.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import java.util.concurrent.Executor;

/**
 * Enables Spring @Async execution with a dedicated thread pool for expense report generation
 * and parallel reminder processing.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "fixtrackTaskExecutor")
    public Executor fixtrackTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("fixtrack-async-");
        executor.initialize();
        return executor;
    }
}
