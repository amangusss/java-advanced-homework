package com.epam.homework.security.bruteforce;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.security")
public record BruteForceProperties(int maxFailedAttempts, Duration blockDuration) {

    public BruteForceProperties {
        if (maxFailedAttempts <= 0) {
            maxFailedAttempts = 3;
        }
        if (blockDuration == null) {
            blockDuration = Duration.ofMinutes(5);
        }
    }
}
