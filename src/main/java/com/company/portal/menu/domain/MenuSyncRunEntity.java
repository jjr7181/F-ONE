package com.company.portal.menu.domain;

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
@Table(name = "\"TB_MENU_SYNC_RUN\"")
public class MenuSyncRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "\"SYNC_RUN_ID\"", nullable = false, updatable = false)
    private UUID syncRunId;

    @Column(name = "\"SYSTEM_ID\"", nullable = false, length = 50)
    private String systemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "\"STATUS\"", nullable = false, length = 20)
    private MenuSyncStatus status;

    @Column(name = "\"STARTED_AT\"", nullable = false)
    private Instant startedAt;

    @Column(name = "\"FINISHED_AT\"")
    private Instant finishedAt;

    @Column(name = "\"MENU_COUNT\"", nullable = false)
    private int menuCount;

    @Column(name = "\"ADDED_COUNT\"", nullable = false)
    private int addedCount;

    @Column(name = "\"UPDATED_COUNT\"", nullable = false)
    private int updatedCount;

    @Column(name = "\"DEACTIVATED_COUNT\"", nullable = false)
    private int deactivatedCount;

    @Column(name = "\"ERROR_CODE\"", length = 100)
    private String errorCode;

    @Column(name = "\"ERROR_MESSAGE\"", length = 500)
    private String errorMessage;

    protected MenuSyncRunEntity() {
    }

    public MenuSyncRunEntity(String systemId) {
        this.systemId = systemId;
        this.status = MenuSyncStatus.RUNNING;
    }

    public void succeed(int menuCount, int addedCount, int updatedCount, int deactivatedCount) {
        this.status = MenuSyncStatus.SUCCEEDED;
        this.finishedAt = Instant.now();
        this.menuCount = menuCount;
        this.addedCount = addedCount;
        this.updatedCount = updatedCount;
        this.deactivatedCount = deactivatedCount;
        this.errorCode = null;
        this.errorMessage = null;
    }

    public void fail(String errorCode, String errorMessage) {
        this.status = MenuSyncStatus.FAILED;
        this.finishedAt = Instant.now();
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    @PrePersist
    void setStartedAt() {
        startedAt = Instant.now();
    }

    public UUID getSyncRunId() {
        return syncRunId;
    }

    public String getSystemId() {
        return systemId;
    }

    public MenuSyncStatus getStatus() {
        return status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public int getMenuCount() {
        return menuCount;
    }

    public int getAddedCount() {
        return addedCount;
    }

    public int getUpdatedCount() {
        return updatedCount;
    }

    public int getDeactivatedCount() {
        return deactivatedCount;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
