package com.epam.homework.secrets.secret;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;

@Service
public class SecretService {

    private final SecretRepository repository;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public SecretService(SecretRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Stores the secret and returns an unguessable one-time token (256 bits of randomness). */
    @Transactional
    public String create(String content, String sender) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(new Secret(token, content, sender, clock.instant()));
        return token;
    }

    public boolean exists(String token) {
        return repository.existsById(token);
    }

    /** Returns the secret and removes it. A second call (or a concurrent loser) gets empty. */
    @Transactional
    public Optional<String> consume(String token) {
        Optional<Secret> secret = repository.findById(token);
        if (secret.isEmpty() || repository.deleteByToken(token) != 1) {
            return Optional.empty();
        }
        return Optional.of(secret.get().getContent());
    }
}
