package com.company.portal.user.domain;

import java.time.Instant;
import java.util.UUID;

import com.company.portal.user.dto.ShortcutLayout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "\"TB_USER_SHORTCUT\"")
public class UserShortcutEntity {

    @Id
    @Column(name = "\"USER_ID\"", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "\"SHORTCUTS\"", nullable = false, columnDefinition = "TEXT")
    private String shortcuts;

    @Enumerated(EnumType.STRING)
    @Column(name = "\"LAYOUT\"", nullable = false, length = 10)
    private ShortcutLayout layout;

    @Column(name = "\"UPDATED_AT\"", nullable = false)
    private Instant updatedAt;

    protected UserShortcutEntity() {
    }

    public UserShortcutEntity(UUID userId, String shortcuts, ShortcutLayout layout, Instant updatedAt) {
        this.userId = userId;
        this.shortcuts = shortcuts;
        this.layout = layout;
        this.updatedAt = updatedAt;
    }

    public String getShortcuts() {
        return shortcuts;
    }

    public ShortcutLayout getLayout() {
        return layout;
    }

    public void update(String shortcuts, ShortcutLayout layout, Instant updatedAt) {
        this.shortcuts = shortcuts;
        this.layout = layout;
        this.updatedAt = updatedAt;
    }
}
