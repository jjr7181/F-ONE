package com.company.portal.menu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.menu.dto.MenuSyncCounts;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;

@ExtendWith(MockitoExtension.class)
class MenuSnapshotApplierTest {

    @Mock
    private SystemMenuRepository systemMenuRepository;

    @Mock
    private PortalMenuRepository portalMenuRepository;

    @InjectMocks
    private MenuSnapshotApplier applier;

    @Test
    void deactivatesMissingMenusWithoutDeletingTheirRecords() {
        SystemMenuEntity existing = new SystemMenuEntity(
                "DISASTER",
                "REMOVED_MENU",
                null,
                "Removed menu",
                "/removed",
                1,
                "Y",
                1,
                Instant.parse("2026-11-01T00:00:00Z"));
        when(systemMenuRepository.findAllBySystemId("DISASTER")).thenReturn(List.of(existing));
        when(portalMenuRepository.findAllBySystemId("DISASTER"))
                .thenReturn(List.of(new PortalMenuEntity("DISASTER", "REMOVED_MENU")));

        MenuSyncCounts counts = applier.apply(
                "DISASTER",
                new MenuMetadataSnapshot("DISASTER", 1, List.of()));

        assertEquals(1, counts.deactivated());
        assertFalse(existing.isActive());
        verify(systemMenuRepository).saveAllAndFlush(List.of(existing));
        verify(portalMenuRepository).saveAllAndFlush(List.of());
    }
}
