package com.company.portal.sso.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SSO_TICKET_AUDIT\"")
public class SsoTicketAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"AUDIT_ID\"", nullable = false, updatable = false)
    private UUID auditId;

    @Column(name = "\"TICKET_ID\"", nullable = false, updatable = false)
    private UUID ticketId;

    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, updatable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, updatable = false, length = 100)
    private String menuCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "\"EVENT_TYPE\"", nullable = false, updatable = false, length = 20)
    private SsoTicketEventType eventType;

    @Column(name = "\"OCCURRED_AT\"", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "\"REQUEST_NONCE_HASH\"", length = 64, updatable = false)
    private String requestNonceHash;

    protected SsoTicketAuditEntity() {
    }

    public SsoTicketAuditEntity(
            UUID ticketId,
            UUID userId,
            String systemId,
            String menuCode,
            SsoTicketEventType eventType,
            Instant occurredAt,
            String requestNonceHash) {
        this.ticketId = ticketId;
        this.userId = userId;
        this.systemId = systemId;
        this.menuCode = menuCode;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.requestNonceHash = requestNonceHash;
    }

    public UUID getTicketId() {
        return ticketId;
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

    public SsoTicketEventType getEventType() {
        return eventType;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getRequestNonceHash() {
        return requestNonceHash;
    }
}
