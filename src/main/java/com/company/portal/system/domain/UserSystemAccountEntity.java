package com.company.portal.system.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_USER_SYSTEM_ACCOUNT\"")
public class UserSystemAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"ACCOUNT_ID\"", nullable = false, updatable = false)
    private UUID accountId;

    @Column(name = "\"USER_ID\"", nullable = false)
    private UUID userId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Column(name = "\"EXTERNAL_LOGIN_ID\"", nullable = false, length = 100)
    private String externalLoginId;

    @Column(name = "\"ENCRYPTED_SECRET\"", nullable = false, columnDefinition = "TEXT")
    private String encryptedSecret;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected UserSystemAccountEntity() {
    }

    public UserSystemAccountEntity(
            UUID userId,
            String systemId,
            String externalLoginId,
            String encryptedSecret) {
        this.userId = userId;
        this.systemId = systemId;
        this.externalLoginId = externalLoginId;
        this.encryptedSecret = encryptedSecret;
    }

    public void update(String externalLoginId, String encryptedSecret) {
        this.externalLoginId = externalLoginId;
        this.encryptedSecret = encryptedSecret;
    }

    @PrePersist
    void setCreationTimestamps() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void setUpdatedTimestamp() {
        updatedAt = Instant.now();
    }

    public UUID getAccountId() {
        return accountId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getSystemId() {
        return systemId;
    }

    public String getExternalLoginId() {
        return externalLoginId;
    }

    public String getEncryptedSecret() {
        return encryptedSecret;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
