package com.epam.homework.security;

import com.epam.homework.security.bruteforce.LoginAttemptRepository;
import com.epam.homework.security.bruteforce.LoginAttemptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(LoginAttemptServiceTest.TestClockConfig.class)
class LoginAttemptServiceTest {

    static final AtomicReference<Instant> NOW = new AtomicReference<>(Instant.parse("2026-01-01T00:00:00Z"));

    @TestConfiguration
    static class TestClockConfig {
        @Bean
        @Primary
        Clock testClock() {
            return new Clock() {
                public ZoneId getZone() { return ZoneOffset.UTC; }
                public Clock withZone(ZoneId zone) { return this; }
                public Instant instant() { return NOW.get(); }
            };
        }
    }

    @Autowired LoginAttemptService service;
    @Autowired LoginAttemptRepository repository;

    @BeforeEach
    void reset() {
        repository.deleteAll();
        NOW.set(Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void blocksOnThirdFailureForFiveMinutes() {
        service.loginFailed("u@x.com");
        service.loginFailed("U@x.com");
        assertThat(service.isBlocked("u@x.com")).isFalse();
        service.loginFailed("u@x.com");
        assertThat(service.isBlocked("u@x.com")).isTrue();
        assertThat(service.blockedUsers()).hasSize(1);
        assertThat(service.blockedUsers().get(0).blockedUntil()).isEqualTo(NOW.get().plus(Duration.ofMinutes(5)));

        NOW.set(NOW.get().plus(Duration.ofMinutes(5)).plusSeconds(1));
        assertThat(service.isBlocked("u@x.com")).isFalse();
        assertThat(service.blockedUsers()).isEmpty();
    }

    @Test
    void failuresAfterExpiredBlockStartCountingAgain() {
        for (int i = 0; i < 3; i++) service.loginFailed("u@x.com");
        NOW.set(NOW.get().plus(Duration.ofMinutes(6)));
        service.loginFailed("u@x.com");
        assertThat(service.isBlocked("u@x.com")).isFalse();
    }

    @Test
    void successResetsCounter() {
        service.loginFailed("u@x.com");
        service.loginFailed("u@x.com");
        service.loginSucceeded("u@x.com");
        service.loginFailed("u@x.com");
        assertThat(service.isBlocked("u@x.com")).isFalse();
    }

    @Test
    void blockIsPersistedInDatabase() {
        for (int i = 0; i < 3; i++) service.loginFailed("p@x.com");
        assertThat(repository.findById("p@x.com")).isPresent();
    }
}
