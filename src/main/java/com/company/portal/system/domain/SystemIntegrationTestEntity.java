package com.company.portal.system.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SYSTEM_INTEGRATION_TEST\"")
public class SystemIntegrationTestEntity {

    @Id
    @Column(name = "\"TEST_ID\"", nullable = false, updatable = false)
    private UUID testId;

    @Column(name = "\"APPLICANT_USER_ID\"", nullable = false)
    private UUID applicantUserId;

    @Column(name = "\"CONFIG_HASH\"", nullable = false, length = 64)
    private String configHash;

    @Column(name = "\"PASSED_AT\"", nullable = false)
    private Instant passedAt;

    @Column(name = "\"EXPIRES_AT\"", nullable = false)
    private Instant expiresAt;

    @Column(name = "\"CONSUMED_AT\"")
    private Instant consumedAt;

    protected SystemIntegrationTestEntity() {
    }

    public SystemIntegrationTestEntity(UUID applicantUserId, String configHash, Instant passedAt, Instant expiresAt) {
        this.testId = UUID.randomUUID();
        this.applicantUserId = applicantUserId;
        this.configHash = configHash;
        this.passedAt = passedAt;
        this.expiresAt = expiresAt;
    }

    @PrePersist
    void initializeId() {
        if (testId == null) testId = UUID.randomUUID();
    }

    public boolean isUsableBy(UUID userId, String expectedHash, Instant now) {
        return applicantUserId.equals(userId)
                && configHash.equals(expectedHash)
                && consumedAt == null
                && expiresAt.isAfter(now);
    }

    public void consume(Instant now) {
        consumedAt = now;
    }

    public UUID getTestId() { return testId; }
    public UUID getApplicantUserId() { return applicantUserId; }
    public String getConfigHash() { return configHash; }
    public Instant getPassedAt() { return passedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConsumedAt() { return consumedAt; }
}
