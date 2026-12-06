package com.epam.homework.security.bruteforce;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LoginAttempt a where a.email = :email")
    Optional<LoginAttempt> findForUpdate(String email);

    List<LoginAttempt> findByBlockedUntilAfterOrderByEmail(Instant now);
}
