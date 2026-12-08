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
@Table(name = "\"TB_SYSTEM_MENU\"")
public class SystemMenuEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"MENU_ID\"", nullable = false, updatable = false)
    private UUID menuId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Column(name = "\"MENU_CODE\"", nullable = false, length = 100)
    private String menuCode;

    @Column(name = "\"PARENT_CODE\"", length = 100)
    private String parentCode;

    @Column(name = "\"MENU_NAME\"", nullable = false, length = 200)
    private String menuName;

    @Column(name = "\"MENU_URL\"", nullable = false, length = 2048)
    private String menuUrl;

    @Column(name = "\"SORT_ORDER\"", nullable = false)
    private int sortOrder;

    @Column(name = "\"USE_YN\"", nullable = false, length = 1)
    private String useYn;

    @Column(name = "\"IS_ACTIVE\"", nullable = false)
    private boolean active;

    @Column(name = "\"SOURCE_VERSION\"", nullable = false)
    private int sourceVersion;

    /**
     * True for a Backend-generated single-entry menu representing direct access to a
     * SSO-not-required system (no external menu API involved). Distinguishes it from
     * menus synchronized from an external system's real menu API.
     */
    @Column(name = "\"IS_SYNTHETIC\"", nullable = false)
    private boolean synthetic;

    @Column(name = "\"LAST_SYNCED_AT\"", nullable = false)
    private Instant lastSyncedAt;

    @Column(name = "\"CREATED_AT\"", nullable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected SystemMenuEntity() {
    }

    public SystemMenuEntity(
            String systemId,
            String menuCode,
            String parentCode,
            String menuName,
            String menuUrl,
            int sortOrder,
            String useYn,
            int sourceVersion,
            Instant syncedAt) {
        this.systemId = systemId;
        this.menuCode = menuCode;
        applySnapshot(parentCode, menuName, menuUrl, sortOrder, useYn, sourceVersion, syncedAt);
    }

    /**
     * Creates the single synthetic menu entry for a SSO-not-required system: a
     * root-level, always-active menu named after the system itself that plugs
     * unchanged into the existing menu-based authorization model.
     */
    public static SystemMenuEntity createSynthetic(
            String systemId, String menuCode, String menuName, String menuUrl, Instant now) {
        SystemMenuEntity menu = new SystemMenuEntity(
                systemId, menuCode, null, menuName, menuUrl, 0, "Y", 0, now);
        menu.synthetic = true;
        return menu;
    }

    public boolean applySnapshot(
            String parentCode,
            String menuName,
            String menuUrl,
            int sortOrder,
            String useYn,
            int sourceVersion,
            Instant syncedAt) {
        boolean changed = !equals(this.parentCode, parentCode)
                || !equals(this.menuName, menuName)
                || !equals(this.menuUrl, menuUrl)
                || this.sortOrder != sortOrder
                || !equals(this.useYn, useYn)
                || this.sourceVersion != sourceVersion;

        this.parentCode = parentCode;
        this.menuName = menuName;
        this.menuUrl = menuUrl;
        this.sortOrder = sortOrder;
        this.useYn = useYn;
        this.active = "Y".equals(useYn);
        this.sourceVersion = sourceVersion;
        this.lastSyncedAt = syncedAt;
        return changed;
    }

    public boolean deactivate(Instant syncedAt) {
        if (!active) {
            lastSyncedAt = syncedAt;
            return false;
        }
        active = false;
        lastSyncedAt = syncedAt;
        return true;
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

    private boolean equals(String left, String right) {
        return left == null ? right == null : left.equals(right);
    }

    public UUID getMenuId() {
        return menuId;
    }

    public String getSystemId() {
        return systemId;
    }

    public String getMenuCode() {
        return menuCode;
    }

    public String getParentCode() {
        return parentCode;
    }

    public String getMenuName() {
        return menuName;
    }

    public String getMenuUrl() {
        return menuUrl;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public String getUseYn() {
        return useYn;
    }

    public boolean isActive() {
        return active;
    }

    public int getSourceVersion() {
        return sourceVersion;
    }

    public Instant getLastSyncedAt() {
        return lastSyncedAt;
    }

    public boolean isSynthetic() {
        return synthetic;
    }
}
