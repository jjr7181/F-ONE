package com.company.portal.sso.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.sso.dto.SsoHandoffRequest;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.user.domain.UserEntity;

class SsoHandoffServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String SYSTEM_ID = "DUMMY_EXTERNAL";
    private static final String MENU_CODE = "WORK_LIST";
    private final SystemMenuAccessValidator accessValidator =
            mock(SystemMenuAccessValidator.class);
    private final ExternalLoginHandoffClient externalLoginClient = mock(ExternalLoginHandoffClient.class);
    private final UserEntity user = mock(UserEntity.class);
    private final SystemEntity system = mock(SystemEntity.class);
    private SsoHandoffService service;

    @BeforeEach
    void setUp() {
        service = new SsoHandoffService(accessValidator, externalLoginClient);
        when(accessValidator.validate(USER_ID, SYSTEM_ID, MENU_CODE))
                .thenReturn(new SystemMenuAccessValidator.MenuAccessContext(
                        user, system, mock(SystemMenuEntity.class), mock(PortalMenuEntity.class)));
        when(system.isSsoRequired()).thenReturn(true);
        when(system.getBaseUrl()).thenReturn("http://localhost:8090");
        when(system.getEmbeddedBaseUrl()).thenReturn("http://localhost:3100/embed/");
        when(system.getSystemId()).thenReturn(SYSTEM_ID);
        when(user.getLoginId()).thenReturn("1180540");
    }

    @Test
    void validatesAccessThenRequestsExternalHandoffAndReturnsIframeUrl() {
        when(externalLoginClient.request("http://localhost:8090", "1180540", MENU_CODE))
                .thenReturn("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");

        var result = service.create(USER_ID, new SsoHandoffRequest(SYSTEM_ID, MENU_CODE));

        assertEquals(
                "http://localhost:3100/sso/consume#code=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                result.iframeUrl());
        verify(accessValidator).validate(USER_ID, SYSTEM_ID, MENU_CODE);
        verify(externalLoginClient).request("http://localhost:8090", "1180540", MENU_CODE);
    }

    @Test
    void propagatesExternalHandoffFailures() {
        when(externalLoginClient.request("http://localhost:8090", "1180540", MENU_CODE))
                .thenThrow(new ApiException(ErrorCode.SSO_HANDOFF_FAILED));
        assertEquals(ErrorCode.SSO_HANDOFF_FAILED,
                assertThrows(ApiException.class,
                        () -> service.create(USER_ID, new SsoHandoffRequest(SYSTEM_ID, MENU_CODE))).errorCode());
    }
}
