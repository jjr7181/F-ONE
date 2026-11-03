package com.company.portal.notice.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_NOTICE\"")
public class NoticeEntity {

    @Id
    @Column(name = "\"NOTICE_ID\"", nullable = false, updatable = false)
    private UUID noticeId;

    @Column(name = "\"TITLE\"", nullable = false, length = 200)
    private String title;

    @Column(name = "\"CONTENT\"", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "\"IS_PINNED\"", nullable = false)
    private boolean pinned;

    @Column(name = "\"IS_DELETED\"", nullable = false)
    private boolean deleted;

    @Column(name = "\"CREATED_BY\"", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "\"UPDATED_BY\"", nullable = false)
    private UUID updatedBy;

    @Column(name = "\"CREATED_AT\"", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected NoticeEntity() {
    }

    public NoticeEntity(String title, String content, boolean pinned, UUID createdBy) {
        this.noticeId = UUID.randomUUID();
        this.title = title;
        this.content = content;
        this.pinned = pinned;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
    }

    public void update(String title, String content, Boolean pinned, UUID updatedBy) {
        this.title = title;
        this.content = content;
        if (pinned != null) {
            this.pinned = pinned;
        }
        this.updatedBy = updatedBy;
    }

    public void softDelete(UUID updatedBy) {
        deleted = true;
        this.updatedBy = updatedBy;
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

    public UUID getNoticeId() {
        return noticeId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public boolean isPinned() {
        return pinned;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public UUID getUpdatedBy() {
        return updatedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
