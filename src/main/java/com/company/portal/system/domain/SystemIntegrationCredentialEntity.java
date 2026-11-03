package com.company.portal.system.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SYSTEM_INTEGRATION_CREDENTIAL\"")
public class SystemIntegrationCredentialEntity {

    @Id
    @Column(name = "\"SYSTEM_ID\"", nullable = false, updatable = false, length = 50)
    private String systemId;

    @Column(name = "\"API_KEY_ID\"", nullable = false, length = 128)
    private String apiKeyId;

    @Column(name = "\"ENCRYPTED_API_SECRET\"", nullable = false, columnDefinition = "TEXT")
    private String encryptedApiSecret;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected SystemIntegrationCredentialEntity() {
    }

    public SystemIntegrationCredentialEntity(
            String systemId,
            String apiKeyId,
            String encryptedApiSecret) {
        this.systemId = systemId;
        this.apiKeyId = apiKeyId;
        this.encryptedApiSecret = encryptedApiSecret;
    }

    public void update(String apiKeyId, String encryptedApiSecret) {
        this.apiKeyId = apiKeyId;
        this.encryptedApiSecret = encryptedApiSecret;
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

    public String getSystemId() {
        return systemId;
    }

    public String getApiKeyId() {
        return apiKeyId;
    }

    public String getEncryptedApiSecret() {
        return encryptedApiSecret;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
