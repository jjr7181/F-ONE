package com.company.portal.user.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_USER_MEMO\"")
public class UserMemoEntity {

    @Id
    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"CONTENT\"", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected UserMemoEntity() {
    }

    public UserMemoEntity(UUID userId, String content, Instant updatedAt) {
        this.userId = userId;
        this.content = content;
        this.updatedAt = updatedAt;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getContent() {
        return content;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(String content, Instant updatedAt) {
        this.content = content;
        this.updatedAt = updatedAt;
    }
}
