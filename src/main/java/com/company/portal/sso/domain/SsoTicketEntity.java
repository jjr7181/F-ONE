package com.company.portal.sso.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SSO_TICKET\"")
public class SsoTicketEntity {

    @Id
    @Column(name = "\"TICKET_ID\"", nullable = false, updatable = false)
    private UUID ticketId;

    @Column(name = "\"TICKET_HASH\"", nullable = false, updatable = false, length = 64, unique = true)
    private String ticketHash;

    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, updatable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, updatable = false, length = 100)
    private String menuCode;

    @Column(name = "\"ISSUED_AT\"", nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "\"EXPIRES_AT\"", nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "\"CONSUMED_AT\"")
    private Instant consumedAt;

    protected SsoTicketEntity() {
    }

    public SsoTicketEntity(
            String ticketHash,
            UUID userId,
            String systemId,
            String menuCode,
            Instant issuedAt,
            Instant expiresAt) {
        this.ticketId = UUID.randomUUID();
        this.ticketHash = ticketHash;
        this.userId = userId;
        this.systemId = systemId;
        this.menuCode = menuCode;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public void consume(Instant consumedAt) {
        this.consumedAt = consumedAt;
    }

    public UUID getTicketId() {
        return ticketId;
    }

    public String getTicketHash() {
        return ticketHash;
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

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }
}
