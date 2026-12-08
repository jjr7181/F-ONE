package com.company.portal.user.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_ADMIN_ACTION_AUDIT\"")
public class AdminActionAuditEntity {

    @Id
    @Column(name = "\"AUDIT_ID\"", nullable = false, updatable = false)
    private UUID auditId;
    @Column(name = "\"ACTOR_USER_ID\"", nullable = false)
    private UUID actorUserId;
    @Column(name = "\"TARGET_TYPE\"", nullable = false, length = 40)
    private String targetType;
    @Column(name = "\"TARGET_ID\"", nullable = false, length = 100)
    private String targetId;
    @Column(name = "\"ACTION\"", nullable = false, length = 40)
    private String action;
    @Column(name = "\"OCCURRED_AT\"", nullable = false)
    private Instant occurredAt;

    protected AdminActionAuditEntity() { }

    public AdminActionAuditEntity(UUID actorUserId, String targetType, String targetId, String action) {
        this.actorUserId = actorUserId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.action = action;
    }

    @PrePersist
    void initialize() {
        if (auditId == null) auditId = UUID.randomUUID();
        if (occurredAt == null) occurredAt = Instant.now();
    }
}
