package com.company.portal.menu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;

import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.MenuSyncRunEntity;
import com.company.portal.menu.domain.MenuSyncStatus;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemService;

@ExtendWith(MockitoExtension.class)
class MenuSyncServiceTest {

    @Mock
    private SystemService systemService;

    @Mock
    private MenuMetadataClient metadataClient;

    @Mock
    private MenuSnapshotApplier snapshotApplier;

    @Mock
    private MenuSyncRunService runService;

    @Mock
    private MenuSyncRunEntity run;

    @InjectMocks
    private MenuSyncService menuSyncService;

    @Test
    void sourceUnavailableRecordsFailureWithoutApplyingSnapshot() {
        UUID runId = UUID.randomUUID();
        when(systemService.getSystemEntity("DISASTER")).thenReturn(new SystemEntity(
                "DISASTER",
                "Disaster portal",
                null,
                "https://disaster.example.com",
                "https://disaster.example.com/embed",
                "https://disaster.example.com/api/portal/auth",
                true,
                true));
        when(run.getSyncRunId()).thenReturn(runId);
        when(runService.start("DISASTER")).thenReturn(run);
        when(metadataClient.fetchSnapshot(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new ResourceAccessException("network error"));
        when(runService.fail(
                runId,
                ErrorCode.MENU_SOURCE_UNAVAILABLE.name(),
                ErrorCode.MENU_SOURCE_UNAVAILABLE.message()))
                .thenReturn(new MenuSyncRunView(
                        runId,
                        "DISASTER",
                        MenuSyncStatus.FAILED,
                        Instant.parse("2026-11-02T05:30:00Z"),
                        Instant.parse("2026-11-02T05:30:01Z"),
                        0,
                        0,
                        0,
                        0,
                        ErrorCode.MENU_SOURCE_UNAVAILABLE.name(),
                        ErrorCode.MENU_SOURCE_UNAVAILABLE.message()));

        MenuSyncRunView result = menuSyncService.synchronize("DISASTER");

        assertEquals(MenuSyncStatus.FAILED, result.status());
        assertEquals(ErrorCode.MENU_SOURCE_UNAVAILABLE.name(), result.errorCode());
        verify(snapshotApplier, never()).apply(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }
}
