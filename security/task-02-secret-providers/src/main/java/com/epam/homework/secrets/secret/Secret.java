package com.epam.homework.secrets.secret;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "secret")
public class Secret {

    @Id
    private String token;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Secret() {
    }

    public Secret(String token, String content, String createdBy, Instant createdAt) {
        this.token = token;
        this.content = content;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public String getToken() {
        return token;
    }

    public String getContent() {
        return content;
    }
}
