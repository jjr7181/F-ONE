package com.company.portal.notice.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_NOTIFICATION\"")
public class NotificationEntity {

    @Id
    @Column(name = "\"NOTIFICATION_ID\"", nullable = false, updatable = false)
    private UUID notificationId;

    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"NOTICE_ID\"", nullable = false, updatable = false)
    private UUID noticeId;

    @Column(name = "\"TITLE\"", nullable = false, length = 200, updatable = false)
    private String title;

    @Column(name = "\"CREATED_AT\"", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "\"READ_AT\"")
    private Instant readAt;

    protected NotificationEntity() {
    }

    public NotificationEntity(UUID userId, UUID noticeId, String title) {
        this.notificationId = UUID.randomUUID();
        this.userId = userId;
        this.noticeId = noticeId;
        this.title = title;
    }

    public void markRead(Instant readAt) {
        if (this.readAt == null) {
            this.readAt = readAt;
        }
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getNotificationId() {
        return notificationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getNoticeId() {
        return noticeId;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
