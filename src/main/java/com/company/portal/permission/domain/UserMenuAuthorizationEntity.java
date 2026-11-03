package com.company.portal.permission.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_USER_MENU_AUTH\"")
public class UserMenuAuthorizationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"AUTH_ID\"", nullable = false, updatable = false)
    private UUID authId;

    @Column(name = "\"USER_ID\"", nullable = false)
    private UUID userId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, length = 100)
    private String menuCode;

    @Column(name = "\"GRANTED_BY\"", nullable = false)
    private UUID grantedBy;

    @Column(name = "\"GRANTED_AT\"", nullable = false)
    private Instant grantedAt;

    @Column(name = "\"IS_ACTIVE\"", nullable = false)
    private boolean active;

    @Column(name = "\"REVOKED_BY\"")
    private UUID revokedBy;

    @Column(name = "\"REVOKED_AT\"")
    private Instant revokedAt;

    protected UserMenuAuthorizationEntity() {
    }

    public UserMenuAuthorizationEntity(
            UUID userId,
            String systemId,
            String menuCode,
            UUID grantedBy) {
        this.userId = userId;
        this.systemId = systemId;
        this.menuCode = menuCode;
        grant(grantedBy);
    }

    public void grant(UUID grantedBy) {
        this.grantedBy = grantedBy;
        this.grantedAt = Instant.now();
        this.active = true;
        this.revokedBy = null;
        this.revokedAt = null;
    }

    public void revoke(UUID revokedBy) {
        this.active = false;
        this.revokedBy = revokedBy;
        this.revokedAt = Instant.now();
    }

    @PrePersist
    void setGrantedAt() {
        if (grantedAt == null) {
            grantedAt = Instant.now();
        }
    }

    public UUID getAuthId() {
        return authId;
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

    public UUID getGrantedBy() {
        return grantedBy;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public boolean isActive() {
        return active;
    }

    public UUID getRevokedBy() {
        return revokedBy;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
