package com.epam.homework.secrets.secret;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface SecretRepository extends JpaRepository<Secret, String> {

    /** Atomic delete: only one concurrent caller gets 1, everyone else gets 0. */
    @Modifying
    @Query("delete from Secret s where s.token = :token")
    int deleteByToken(String token);
}
