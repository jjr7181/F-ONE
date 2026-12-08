package com.company.portal.menu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.MenuAuthRequestEntity;
import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.system.service.SystemService;

@ExtendWith(MockitoExtension.class)
class MenuQueryServiceTest {

    @Mock
    private SystemMenuRepository systemMenuRepository;

    @Mock
    private PortalMenuRepository portalMenuRepository;

    @Mock
    private SystemService systemService;

    @Mock
    private SystemRepository systemRepository;

    @Mock
    private UserMenuAuthorizationRepository authorizationRepository;

    @Mock
    private MenuAuthRequestRepository requestRepository;

    @InjectMocks
    private MenuQueryService menuQueryService;

    @Test
    void approvedMenuIsHiddenAfterSourceMenuBecomesInactive() {
        UUID userId = UUID.randomUUID();
        UserMenuAuthorizationEntity authorization = new UserMenuAuthorizationEntity(
                userId,
                "DISASTER",
                "TRAINING_LIST",
                UUID.randomUUID());
        when(authorizationRepository.findAllByUserIdAndActiveTrueOrderBySystemIdAscMenuCodeAsc(userId))
                .thenReturn(List.of(authorization));
        when(systemRepository.findAllBySystemIdIn(List.of("DISASTER")))
                .thenReturn(List.of(activeSystem()));
        when(systemMenuRepository.findAllBySystemIdInAndMenuCodeIn(
                List.of("DISASTER"),
                List.of("TRAINING_LIST")))
                .thenReturn(List.of(menu("N")));
        when(portalMenuRepository.findAllBySystemIdInAndMenuCodeIn(
                List.of("DISASTER"),
                List.of("TRAINING_LIST")))
                .thenReturn(List.of(new PortalMenuEntity("DISASTER", "TRAINING_LIST")));

        List<MenuView> menus = menuQueryService.findUserMenus(userId);

        assertEquals(List.of(), menus);
    }

    @Test
    void requestableMenusExcludeApprovedAndPendingEntries() {
        UUID userId = UUID.randomUUID();
        UserMenuAuthorizationEntity authorization = new UserMenuAuthorizationEntity(
                userId,
                "DISASTER",
                "AUTHORIZED",
                UUID.randomUUID());
        MenuAuthRequestEntity request = new MenuAuthRequestEntity(
                userId,
                "DISASTER",
                "PENDING",
                null);
        when(systemMenuRepository.findAllByActiveTrueOrderBySystemIdAscSortOrderAscMenuCodeAsc())
                .thenReturn(List.of(menu("Y", "OPEN"), menu("Y", "AUTHORIZED"), menu("Y", "PENDING")));
        when(systemRepository.findAllBySystemIdIn(List.of("DISASTER")))
                .thenReturn(List.of(activeSystem()));
        when(portalMenuRepository.findAllBySystemIdIn(List.of("DISASTER")))
                .thenReturn(List.of(
                        new PortalMenuEntity("DISASTER", "OPEN"),
                        new PortalMenuEntity("DISASTER", "AUTHORIZED"),
                        new PortalMenuEntity("DISASTER", "PENDING")));
        when(authorizationRepository.findAllByUserIdAndActiveTrue(userId))
                .thenReturn(List.of(authorization));
        when(requestRepository.findAllByUserIdAndStatusOrderBySystemIdAscMenuCodeAsc(
                userId,
                MenuAuthRequestStatus.PENDING))
                .thenReturn(List.of(request));

        List<MenuView> menus = menuQueryService.findRequestableMenus(userId);

        assertEquals(1, menus.size());
        assertEquals("OPEN", menus.getFirst().menuCode());
    }

    private SystemMenuEntity menu(String useYn) {
        return menu(useYn, "TRAINING_LIST");
    }

    private SystemMenuEntity menu(String useYn, String menuCode) {
        return new SystemMenuEntity(
                "DISASTER",
                menuCode,
                null,
                menuCode,
                "/embed/" + menuCode.toLowerCase(),
                1,
                useYn,
                1,
                Instant.now());
    }

    private SystemEntity activeSystem() {
        return new SystemEntity(
                "DISASTER",
                "장애모의훈련 포탈",
                null,
                "https://disaster.example.com",
                "https://disaster.example.com/embed",
                "https://disaster.example.com/api/portal/auth",
                true,
                true);
    }
}
