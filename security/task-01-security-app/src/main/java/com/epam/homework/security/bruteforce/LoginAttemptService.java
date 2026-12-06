package com.epam.homework.security.bruteforce;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Counts failed logins per email and blocks the email for a fixed time after too many failures.
 * State is stored in the database, so blocks survive restarts and are shared by all instances.
 */
@Service
public class LoginAttemptService {

    public record BlockedUser(String email, Instant blockedUntil) {
    }

    private final LoginAttemptRepository repository;
    private final BruteForceProperties properties;
    private final Clock clock;
    private final TransactionTemplate tx;

    public LoginAttemptService(LoginAttemptRepository repository, BruteForceProperties properties, Clock clock,
                               PlatformTransactionManager txManager) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.tx = new TransactionTemplate(txManager);
    }

    public void loginFailed(String email) {
        String key = key(email);
        try {
            tx.executeWithoutResult(status -> registerFailure(key));
        } catch (DataIntegrityViolationException e) {
            tx.executeWithoutResult(status -> registerFailure(key)); // first failures raced on insert; row exists now
        }
    }

    private void registerFailure(String key) {
        Instant now = clock.instant();
        LoginAttempt attempt = repository.findForUpdate(key).orElseGet(() -> new LoginAttempt(key));
        if (attempt.isBlockedAt(now)) {
            return; // already blocked, do not extend
        }
        int failures = (attempt.getBlockedUntil() != null ? 0 : attempt.getFailures()) + 1; // expired block -> start over
        attempt.setFailures(failures);
        attempt.setBlockedUntil(failures >= properties.maxFailedAttempts() ? now.plus(properties.blockDuration()) : null);
        repository.saveAndFlush(attempt);
    }

    @Transactional
    public void loginSucceeded(String email) {
        repository.deleteById(key(email));
    }

    @Transactional(readOnly = true)
    public boolean isBlocked(String email) {
        return repository.findById(key(email)).map(a -> a.isBlockedAt(clock.instant())).orElse(false);
    }

    @Transactional(readOnly = true)
    public List<BlockedUser> blockedUsers() {
        return repository.findByBlockedUntilAfterOrderByEmail(clock.instant()).stream()
                .map(a -> new BlockedUser(a.getEmail(), a.getBlockedUntil()))
                .toList();
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
