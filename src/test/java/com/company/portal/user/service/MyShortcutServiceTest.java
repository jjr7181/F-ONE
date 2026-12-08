package com.company.portal.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.common.exception.ApiException;
import com.company.portal.user.domain.UserShortcutEntity;
import com.company.portal.user.dto.ShortcutItem;
import com.company.portal.user.dto.ShortcutLayout;
import com.company.portal.user.dto.ShortcutType;
import com.company.portal.user.repository.UserShortcutRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class MyShortcutServiceTest {

    @Mock
    private UserShortcutRepository repository;

    private MyShortcutService service;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new MyShortcutService(repository, new ObjectMapper());
    }

    private static ShortcutItem external(String label, String target) {
        return new ShortcutItem(ShortcutType.EXTERNAL, label, target);
    }

    @Test
    void returnsNullWhenNothingSaved() {
        when(repository.findById(userId)).thenReturn(Optional.empty());

        assertNull(service.getShortcuts(userId).shortcuts());
    }

    @Test
    void savesAndReadsBackShortcutsWithNormalizedUrl() {
        when(repository.findById(userId)).thenReturn(Optional.empty());

        var saved = service.saveShortcuts(userId, List.of(
                new ShortcutItem(ShortcutType.PORTAL, " 공지사항 ", "/notices"),
                external("네이버", "www.naver.com")), null);

        assertEquals("공지사항", saved.shortcuts().get(0).label());
        assertEquals("https://www.naver.com", saved.shortcuts().get(1).target());

        var stored = new UserShortcutEntity(userId,
                "[{\"type\":\"EXTERNAL\",\"label\":\"네이버\",\"target\":\"https://www.naver.com\"}]",
                ShortcutLayout.HORIZONTAL, Instant.now());
        when(repository.findById(userId)).thenReturn(Optional.of(stored));
        assertEquals(ShortcutLayout.HORIZONTAL, service.getShortcuts(userId).layout());
        assertEquals("네이버", service.getShortcuts(userId).shortcuts().get(0).label());
        assertEquals(ShortcutLayout.HORIZONTAL, service.getShortcuts(userId).layout());
    }

    @Test
    void layoutDefaultsToVerticalAndIsKeptWhenOmitted() {
        when(repository.findById(userId)).thenReturn(Optional.empty());
        assertEquals(ShortcutLayout.VERTICAL, service.getShortcuts(userId).layout());
        assertEquals(ShortcutLayout.VERTICAL, service.saveShortcuts(userId, List.of(), null).layout());

        var stored = new UserShortcutEntity(userId, "[]", ShortcutLayout.HORIZONTAL, Instant.now());
        when(repository.findById(userId)).thenReturn(Optional.of(stored));
        assertEquals(ShortcutLayout.HORIZONTAL, service.saveShortcuts(userId, List.of(), null).layout());
        assertEquals(ShortcutLayout.VERTICAL,
                service.saveShortcuts(userId, List.of(), ShortcutLayout.VERTICAL).layout());
    }

    @Test
    void emptyListIsAllowed() {
        when(repository.findById(userId)).thenReturn(Optional.empty());

        assertEquals(0, service.saveShortcuts(userId, List.of(), null).shortcuts().size());
    }

    @Test
    void keepsHttpAndPortOnLocalAddresses() {
        assertEquals("http://192.168.0.10:8080/app", MyShortcutService.normalizeUrl("http://192.168.0.10:8080/app"));
        assertEquals("https://localhost:3000", MyShortcutService.normalizeUrl("localhost:3000"));
    }

    @Test
    void rejectsUnsafeOrInvalidTargets() {
        for (String bad : List.of("javascript:alert(1)", "data:text/html,x", "mailto:a@b.com",
                "ftp://example.com", "https://user:pw@example.com", "http://", "not a url")) {
            assertThrows(ApiException.class, () -> MyShortcutService.normalizeUrl(bad), bad);
        }
        assertThrows(ApiException.class, () -> service.saveShortcuts(userId,
                List.of(new ShortcutItem(ShortcutType.PORTAL, "관리", "/admin/users")), null));
        verify(repository, never()).save(any());
    }
}
