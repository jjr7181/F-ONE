package com.company.portal.menu.domain;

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
@Table(name = "\"TB_PORTAL_MENU\"")
public class PortalMenuEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"PORTAL_MENU_ID\"", nullable = false, updatable = false)
    private UUID portalMenuId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, length = 100)
    private String menuCode;

    @Column(name = "\"DISPLAY_NAME\"", length = 200)
    private String displayName;

    @Column(name = "\"DISPLAY_URL\"", length = 2048)
    private String displayUrl;

    @Column(name = "\"SORT_ORDER\"")
    private Integer sortOrder;

    @Column(name = "\"IS_VISIBLE\"", nullable = false)
    private boolean visible;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected PortalMenuEntity() {
    }

    public PortalMenuEntity(String systemId, String menuCode) {
        this.systemId = systemId;
        this.menuCode = menuCode;
        this.visible = true;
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

    public String getMenuCode() {
        return menuCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDisplayUrl() {
        return displayUrl;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public boolean isVisible() {
        return visible;
    }
}
