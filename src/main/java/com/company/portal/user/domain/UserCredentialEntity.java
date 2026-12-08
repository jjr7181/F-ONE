package com.company.portal.user.domain;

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
@Table(name = "\"TB_USER_CREDENTIAL\"")
public class UserCredentialEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"CREDENTIAL_ID\"", nullable = false, updatable = false)
    private UUID credentialId;

    @Column(name = "\"USER_ID\"", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "\"PASSWORD_HASH\"", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "\"PASSWORD_UPDATED_AT\"", nullable = false)
    private Instant passwordUpdatedAt;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected UserCredentialEntity() {
    }

    public UserCredentialEntity(UUID userId, String passwordHash) {
        this.userId = userId;
        this.passwordHash = passwordHash;
    }

    @PrePersist
    void setCreationTimestamps() {
        Instant now = Instant.now();
        passwordUpdatedAt = now;
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void setUpdatedTimestamp() {
        updatedAt = Instant.now();
    }

    public UUID getCredentialId() {
        return credentialId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void changePassword(String encodedPassword) {
        passwordHash = encodedPassword;
        passwordUpdatedAt = Instant.now();
    }
}
