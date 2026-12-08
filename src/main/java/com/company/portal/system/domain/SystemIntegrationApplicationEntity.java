package com.company.portal.system.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SYSTEM_INTEGRATION_APPLICATION\"")
public class SystemIntegrationApplicationEntity {

    @Id
    @Column(name = "\"APPLICATION_ID\"", nullable = false, updatable = false)
    private UUID applicationId;
    @Column(name = "\"APPLICANT_USER_ID\"", nullable = false)
    private UUID applicantUserId;
    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;
    @Column(name = "\"SYSTEM_NAME\"", nullable = false, length = 100)
    private String systemName;
    @Column(name = "\"DESCRIPTION\"", columnDefinition = "TEXT")
    private String description;
    @Column(name = "\"BASE_URL\"", nullable = false, length = 2048)
    private String baseUrl;
    @Column(name = "\"EMBEDDED_BASE_URL\"", nullable = false, length = 2048)
    private String embeddedBaseUrl;
    @Column(name = "\"MENU_API_PATH\"", length = 512)
    private String menuApiPath;
    @Column(name = "\"TEST_ID\"", nullable = false)
    private UUID testId;
    @Column(name = "\"SSO_REQUIRED\"", nullable = false)
    private boolean ssoRequired;
    @Column(name = "\"REQUEST_MESSAGE\"", length = 500)
    private String requestMessage;
    @Enumerated(EnumType.STRING)
    @Column(name = "\"STATUS\"", nullable = false, length = 20)
    private SystemIntegrationApplicationStatus status;
    @Column(name = "\"SUBMITTED_AT\"", nullable = false)
    private Instant submittedAt;
    @Column(name = "\"DECIDED_AT\"")
    private Instant decidedAt;
    @Column(name = "\"DECIDED_BY\"")
    private UUID decidedBy;
    @Column(name = "\"DECISION_REASON\"", length = 500)
    private String decisionReason;
    @Column(name = "\"MENU_SYNC_STATUS\"", nullable = false, length = 20)
    private String menuSyncStatus;
    @Column(name = "\"MENU_SYNC_RUN_ID\"")
    private UUID menuSyncRunId;
    @Column(name = "\"MENU_SYNC_ERROR\"", length = 500)
    private String menuSyncError;
    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected SystemIntegrationApplicationEntity() {
    }

    public SystemIntegrationApplicationEntity(UUID applicantUserId, String systemId, String systemName,
            String description, String baseUrl, String embeddedBaseUrl, String menuApiPath,
            UUID testId, boolean ssoRequired, String requestMessage) {
        this.applicantUserId = applicantUserId;
        this.systemId = systemId;
        this.systemName = systemName;
        this.description = description;
        this.baseUrl = baseUrl;
        this.embeddedBaseUrl = embeddedBaseUrl;
        this.menuApiPath = menuApiPath;
        this.testId = testId;
        this.ssoRequired = ssoRequired;
        this.requestMessage = requestMessage;
        this.status = SystemIntegrationApplicationStatus.PENDING;
        this.menuSyncStatus = "NOT_STARTED";
    }

    public void approve(UUID adminUserId, Instant now) {
        if (status != SystemIntegrationApplicationStatus.PENDING) throw new IllegalStateException("Application is not pending");
        status = SystemIntegrationApplicationStatus.APPROVED;
        decidedBy = adminUserId;
        decidedAt = now;
        menuSyncStatus = "PENDING";
    }

    public void reject(UUID adminUserId, String reason, Instant now) {
        if (status != SystemIntegrationApplicationStatus.PENDING) throw new IllegalStateException("Application is not pending");
        status = SystemIntegrationApplicationStatus.REJECTED;
        decidedBy = adminUserId;
        decidedAt = now;
        decisionReason = reason;
    }

    public void cancel() {
        if (status != SystemIntegrationApplicationStatus.PENDING) throw new IllegalStateException("Application is not pending");
        status = SystemIntegrationApplicationStatus.CANCELLED;
    }

    public void recordMenuSync(UUID syncRunId, String syncStatus, String error) {
        menuSyncRunId = syncRunId;
        menuSyncStatus = syncStatus;
        menuSyncError = error;
    }

    @PrePersist
    void initialize() {
        Instant now = Instant.now();
        if (applicationId == null) applicationId = UUID.randomUUID();
        if (submittedAt == null) submittedAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void updateTimestamp() { updatedAt = Instant.now(); }

    public UUID getApplicationId() { return applicationId; }
    public UUID getApplicantUserId() { return applicantUserId; }
    public String getSystemId() { return systemId; }
    public String getSystemName() { return systemName; }
    public String getDescription() { return description; }
    public String getBaseUrl() { return baseUrl; }
    public String getEmbeddedBaseUrl() { return embeddedBaseUrl; }
    public String getMenuApiPath() { return menuApiPath; }
    public UUID getTestId() { return testId; }
    public boolean getSsoRequired() { return ssoRequired; }
    public String getRequestMessage() { return requestMessage; }
    public SystemIntegrationApplicationStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getDecidedAt() { return decidedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public String getDecisionReason() { return decisionReason; }
    public String getMenuSyncStatus() { return menuSyncStatus; }
    public UUID getMenuSyncRunId() { return menuSyncRunId; }
    public String getMenuSyncError() { return menuSyncError; }
}
