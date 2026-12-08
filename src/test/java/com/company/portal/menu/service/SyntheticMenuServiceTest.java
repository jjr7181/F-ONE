package com.company.portal.menu.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;

class SyntheticMenuServiceTest {

    private static final String SYSTEM_ID = "DUMMY_EXTERNAL";
    private static final UUID ADMIN_ID = UUID.randomUUID();

    private final SystemMenuRepository systemMenuRepository = mock(SystemMenuRepository.class);
    private final PortalMenuRepository portalMenuRepository = mock(PortalMenuRepository.class);
    private final UserMenuAuthorizationRepository authorizationRepository =
            mock(UserMenuAuthorizationRepository.class);
    private final SyntheticMenuService service = new SyntheticMenuService(
            systemMenuRepository, portalMenuRepository, authorizationRepository);

    @Test
    void createsSyntheticMenuRowsWhenAbsent() {
        when(systemMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.empty());
        when(portalMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.empty());

        service.ensureSyntheticMenu(SYSTEM_ID, "Dummy External", "/");

        verify(systemMenuRepository).saveAndFlush(any(SystemMenuEntity.class));
        verify(portalMenuRepository).saveAndFlush(any(PortalMenuEntity.class));
    }

    @Test
    void doesNotDuplicateSyntheticMenuOnRetriedApproval() {
        when(systemMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.of(SystemMenuEntity.createSynthetic(
                        SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE, "Dummy External", "/",
                        java.time.Instant.now())));
        when(portalMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.of(new PortalMenuEntity(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE)));

        service.ensureSyntheticMenu(SYSTEM_ID, "Dummy External", "/");

        verify(systemMenuRepository, never()).saveAndFlush(any());
        verify(portalMenuRepository, never()).saveAndFlush(any());
    }

    @Test
    void revokesActiveSyntheticAuthorizationsAndDeletesSyntheticMenuOnTransition() {
        UserMenuAuthorizationEntity activeAuth = new UserMenuAuthorizationEntity(
                UUID.randomUUID(), SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE, UUID.randomUUID());
        UserMenuAuthorizationEntity alreadyRevokedAuth = new UserMenuAuthorizationEntity(
                UUID.randomUUID(), SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE, UUID.randomUUID());
        alreadyRevokedAuth.revoke(UUID.randomUUID());
        when(authorizationRepository.findAllBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(List.of(activeAuth, alreadyRevokedAuth));
        SystemMenuEntity syntheticSystemMenu = SystemMenuEntity.createSynthetic(
                SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE, "Dummy External", "/", java.time.Instant.now());
        PortalMenuEntity syntheticPortalMenu = new PortalMenuEntity(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE);
        when(systemMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.of(syntheticSystemMenu));
        when(portalMenuRepository.findBySystemIdAndMenuCode(SYSTEM_ID, SyntheticMenuService.SYNTHETIC_MENU_CODE))
                .thenReturn(Optional.of(syntheticPortalMenu));

        service.replaceSyntheticMenuWithRealSync(SYSTEM_ID, ADMIN_ID);

        assertFalse(activeAuth.isActive());
        assertTrue(alreadyRevokedAuth.isActive() == false);
        verify(systemMenuRepository).delete(syntheticSystemMenu);
        verify(portalMenuRepository).delete(syntheticPortalMenu);
    }

    @Test
    void recognizesSyntheticMenuCode() {
        assertTrue(service.isSyntheticMenuCode(SyntheticMenuService.SYNTHETIC_MENU_CODE));
        assertFalse(service.isSyntheticMenuCode("REAL_MENU_CODE"));
    }
}
