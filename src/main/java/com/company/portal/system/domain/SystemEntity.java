package com.company.portal.system.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_SYSTEM\"")
public class SystemEntity {

    @Id
    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50, updatable = false)
    private String systemId;

    @Column(name = "\"SYSTEM_NAME\"", nullable = false, length = 100)
    private String systemName;

    @Column(name = "\"DESCRIPTION\"", columnDefinition = "TEXT")
    private String description;

    @Column(name = "\"BASE_URL\"", nullable = false, length = 2048)
    private String baseUrl;

    @Column(name = "\"EMBEDDED_BASE_URL\"", nullable = false, length = 2048)
    private String embeddedBaseUrl;

    @Column(name = "\"AUTH_API_URL\"", length = 2048)
    private String authApiUrl;

    @Column(name = "\"IS_ENABLED\"", nullable = false)
    private boolean enabled;

    @Column(name = "\"SSO_REQUIRED\"", nullable = false)
    private boolean ssoRequired;

    /**
     * External menu-metadata API path used for menu synchronization. Null for a
     * SSO-not-required system that has not yet gone through SSO activation (such a
     * system has no menu API configured; F-ONE serves a synthetic, single-entry menu
     * instead). Populated once an admin activates SSO for the system.
     */
    @Column(name = "\"MENU_API_PATH\"", length = 512)
    private String menuApiPath;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected SystemEntity() {
    }

    public SystemEntity(
            String systemId,
            String systemName,
            String description,
            String baseUrl,
            String embeddedBaseUrl,
            String authApiUrl,
            boolean enabled,
            boolean ssoRequired) {
        this.systemId = systemId;
        this.systemName = systemName;
        this.description = description;
        this.baseUrl = baseUrl;
        this.embeddedBaseUrl = embeddedBaseUrl;
        this.authApiUrl = authApiUrl;
        this.enabled = enabled;
        this.ssoRequired = ssoRequired;
    }

    public void update(
            String systemName,
            String description,
            String baseUrl,
            String embeddedBaseUrl,
            String authApiUrl,
            Boolean enabled) {
        if (systemName != null) {
            this.systemName = systemName;
        }
        if (description != null) {
            this.description = description;
        }
        if (baseUrl != null) {
            this.baseUrl = baseUrl;
        }
        if (embeddedBaseUrl != null) {
            this.embeddedBaseUrl = embeddedBaseUrl;
        }
        if (authApiUrl != null) {
            this.authApiUrl = authApiUrl;
        }
        if (enabled != null) {
            this.enabled = enabled;
        }
    }

    /**
     * Switches a system from SSO-not-required to SSO-required. This is intentionally a
     * narrow, dedicated transition (separate from {@link #update}) because enabling SSO
     * requires the stricter verification performed by the SSO activation flow, not the
     * general system-update validation.
     */
    public void activateSso() {
        this.ssoRequired = true;
    }

    /**
     * Stores the external menu-metadata API path to use for this system's menu
     * synchronization. Used both when a SSO-required system is registered (the path is
     * already known at that point) and when a SSO-not-required system is later
     * activated for SSO (the admin supplies the path at activation time).
     */
    public void setMenuApiPath(String menuApiPath) {
        this.menuApiPath = menuApiPath;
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

    public String getSystemName() {
        return systemName;
    }

    public String getDescription() {
        return description;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getEmbeddedBaseUrl() {
        return embeddedBaseUrl;
    }

    public String getAuthApiUrl() {
        return authApiUrl;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isSsoRequired() {
        return ssoRequired;
    }

    public String getMenuApiPath() {
        return menuApiPath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
