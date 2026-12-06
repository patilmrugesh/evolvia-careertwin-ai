package com.evolvia.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * Exposes non-sensitive build/version metadata on {@code /actuator/info}
 * while keeping {@code management.info.env.enabled=false}.
 */
@Configuration
public class ActuatorInfoConfig {

    @Bean
    public InfoContributor evolviaAppInfoContributor(
            @Value("${info.app.name:evolvia-backend}") String appName,
            @Value("${info.app.version:1.2.0}") String appVersion) {
        return builder -> builder.withDetail("app", Map.of(
                "name", appName,
                "version", appVersion
        ));
    }
}
