package com.gazeus.clippercreator.project;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class ClipGenerationExecutorConfig {

    @Bean
    public ThreadPoolTaskExecutor clipGenerationExecutor(ClipGenerationProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(properties.getMaxSimultaneousProcesses());
        executor.setMaxPoolSize(properties.getMaxSimultaneousProcesses());
        executor.setQueueCapacity(properties.getQueueCapacity());
        executor.setThreadNamePrefix("clip-generation-");
        executor.initialize();
        return executor;
    }
}
