package com.company.portal.user.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_USER_HOME_LAYOUT\"")
public class UserHomeLayoutEntity {

    @Id
    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"WIDGET_POSITIONS\"", nullable = false, length = 500)
    private String widgetPositions;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected UserHomeLayoutEntity() {
    }

    public UserHomeLayoutEntity(UUID userId, String widgetPositions, Instant updatedAt) {
        this.userId = userId;
        this.widgetPositions = widgetPositions;
        this.updatedAt = updatedAt;
    }

    public String getWidgetPositions() {
        return widgetPositions;
    }

    public void update(String widgetPositions, Instant updatedAt) {
        this.widgetPositions = widgetPositions;
        this.updatedAt = updatedAt;
    }
}
