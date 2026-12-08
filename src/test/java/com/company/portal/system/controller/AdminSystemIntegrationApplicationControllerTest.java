package com.company.portal.system.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.company.portal.menu.domain.MenuSyncStatus;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.menu.service.MenuSyncService;
import com.company.portal.menu.service.SyntheticMenuService;
import com.company.portal.system.dto.SystemIntegrationApplicationView;
import com.company.portal.system.service.SystemIntegrationApplicationService;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.service.PortalUserPrincipal;

class AdminSystemIntegrationApplicationControllerTest {

    private final SystemIntegrationApplicationService service = mock(SystemIntegrationApplicationService.class);
    private final MenuSyncService menuSyncService = mock(MenuSyncService.class);
    private final SyntheticMenuService syntheticMenuService = mock(SyntheticMenuService.class);
    private final AdminSystemIntegrationApplicationController controller =
            new AdminSystemIntegrationApplicationController(service, menuSyncService, syntheticMenuService);

    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID APPLICATION_ID = UUID.randomUUID();
    private static final PortalUserPrincipal ADMIN = new PortalUserPrincipal(
            ADMIN_ID, "admin001", "hash", PortalRole.ADMIN, true);

    @Test
    void approvingSsoRequiredApplicationRunsRealMenuSyncInsteadOfSyntheticMenu() {
        SystemIntegrationApplicationView approved = ssoApplicationView(true);
        when(service.approve(ADMIN_ID, APPLICATION_ID)).thenReturn(approved);
        when(menuSyncService.synchronize("DUMMY_EXTERNAL")).thenReturn(
                new MenuSyncRunView(UUID.randomUUID(), "DUMMY_EXTERNAL", MenuSyncStatus.SUCCEEDED,
                        Instant.now(), Instant.now(), 3, 3, 0, 0, null, null));
        when(service.findApplication(APPLICATION_ID)).thenReturn(approved);

        controller.approve(ADMIN, APPLICATION_ID);

        verify(menuSyncService).synchronize("DUMMY_EXTERNAL");
        verify(service).recordMenuSync(eq(APPLICATION_ID), any(UUID.class), eq("SUCCEEDED"), isNull());
        verify(syntheticMenuService, never()).ensureSyntheticMenu(any(), any(), any());
    }

    @Test
    void approvingNonSsoApplicationCreatesSyntheticMenuInsteadOfRealSync() {
        SystemIntegrationApplicationView approved = ssoApplicationView(false);
        when(service.approve(ADMIN_ID, APPLICATION_ID)).thenReturn(approved);
        when(service.findApplication(APPLICATION_ID)).thenReturn(approved);

        controller.approve(ADMIN, APPLICATION_ID);

        verify(syntheticMenuService).ensureSyntheticMenu("DUMMY_EXTERNAL", "Dummy External", "/");
        verify(service).recordMenuSync(APPLICATION_ID, null, "SYNTHETIC", null);
        verify(menuSyncService, never()).synchronize(any());
    }

    private SystemIntegrationApplicationView ssoApplicationView(boolean ssoRequired) {
        return new SystemIntegrationApplicationView(
                APPLICATION_ID, UUID.randomUUID(), "applicant", "DUMMY_EXTERNAL", "Dummy External", null,
                "https://system.example.com", "https://system.example.com/embed",
                ssoRequired ? "/api/portal/menus" : null, ssoRequired, "신청 사유", "APPROVED",
                Instant.now(), Instant.now(), ADMIN_ID, null, "PENDING", null, null);
    }
}
