package com.company.portal.sso.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.sso.dto.MenuAccessRequest;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.user.domain.UserEntity;

class SsoTicketServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String SYSTEM_ID = "DUMMY_EXTERNAL";
    private static final String MENU_CODE = "WORK_LIST";
    private static final Instant NOW = Instant.parse("2026-11-03T00:00:00Z");
    private final SystemMenuAccessValidator accessValidator =
            mock(SystemMenuAccessValidator.class);
    private SsoTicketService service;

    @BeforeEach
    void setUp() {
        service = new SsoTicketService(accessValidator);
    }

    @Test
    void resolvesNonSsoMenuUrlAfterAccessValidation() {
        SystemEntity system = mock(SystemEntity.class);
        when(system.isSsoRequired()).thenReturn(false);
        when(system.getSystemId()).thenReturn(SYSTEM_ID);
        when(system.getEmbeddedBaseUrl()).thenReturn("http://localhost:8090/embed/");
        SystemMenuEntity menu = mock(SystemMenuEntity.class);
        when(menu.getMenuCode()).thenReturn(MENU_CODE);
        when(menu.getMenuUrl()).thenReturn("/embed/work/list");
        PortalMenuEntity portalMenu = mock(PortalMenuEntity.class);
        when(accessValidator.validate(USER_ID, SYSTEM_ID, MENU_CODE))
                .thenReturn(new SystemMenuAccessValidator.MenuAccessContext(
                        mock(UserEntity.class), system, menu, portalMenu));

        var result = service.verifyMenuAccess(
                USER_ID, new MenuAccessRequest(SYSTEM_ID, MENU_CODE));

        assertEquals("http://localhost:8090/embed/work/list", result.targetUrl());
    }
}
