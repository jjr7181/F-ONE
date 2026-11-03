package com.company.portal.permission.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_MENU_AUTH_REQUEST\"")
public class MenuAuthRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"REQUEST_ID\"", nullable = false, updatable = false)
    private UUID requestId;

    @Column(name = "\"USER_ID\"", nullable = false)
    private UUID userId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, length = 100)
    private String menuCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "\"STATUS\"", nullable = false, length = 20)
    private MenuAuthRequestStatus status;

    @Column(name = "\"REQUEST_MESSAGE\"", length = 500)
    private String requestMessage;

    @Column(name = "\"DECISION_REASON\"", length = 500)
    private String decisionReason;

    @Column(name = "\"REQUESTED_AT\"", nullable = false)
    private Instant requestedAt;

    @Column(name = "\"PROCESSED_AT\"")
    private Instant processedAt;

    @Column(name = "\"PROCESSED_BY\"")
    private UUID processedBy;

    protected MenuAuthRequestEntity() {
    }

    public MenuAuthRequestEntity(
            UUID userId,
            String systemId,
            String menuCode,
            String requestMessage) {
        this.userId = userId;
        this.systemId = systemId;
        this.menuCode = menuCode;
        this.requestMessage = requestMessage;
        this.status = MenuAuthRequestStatus.PENDING;
    }

    public void approve(UUID adminUserId, String reason) {
        status = MenuAuthRequestStatus.APPROVED;
        processedBy = adminUserId;
        processedAt = Instant.now();
        decisionReason = reason;
    }

    public void reject(UUID adminUserId, String reason) {
        status = MenuAuthRequestStatus.REJECTED;
        processedBy = adminUserId;
        processedAt = Instant.now();
        decisionReason = reason;
    }

    public void cancel() {
        status = MenuAuthRequestStatus.CANCELLED;
        processedAt = Instant.now();
    }

    public void revoke(UUID adminUserId, String reason) {
        status = MenuAuthRequestStatus.REVOKED;
        processedBy = adminUserId;
        processedAt = Instant.now();
        decisionReason = reason;
    }

    @PrePersist
    void setRequestedAt() {
        requestedAt = Instant.now();
    }

    public UUID getRequestId() {
        return requestId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getSystemId() {
        return systemId;
    }

    public String getMenuCode() {
        return menuCode;
    }

    public MenuAuthRequestStatus getStatus() {
        return status;
    }

    public String getRequestMessage() {
        return requestMessage;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public UUID getProcessedBy() {
        return processedBy;
    }
}
