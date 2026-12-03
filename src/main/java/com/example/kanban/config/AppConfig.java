package com.example.kanban.config;

import com.example.kanban.service.CurrentUserProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(LocalUserProperties.class)
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CurrentUserProvider currentUserProvider(LocalUserProperties properties) {
        return new LocalCurrentUserProvider(properties);
    }
}
