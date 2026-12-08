package com.company.portal.permission.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.MenuAuthRequestEntity;
import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.dto.CreateMenuAuthRequest;
import com.company.portal.permission.dto.CreateBatchMenuAuthRequest;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemService;
import com.company.portal.user.domain.PortalRole;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;
import com.company.portal.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class MenuPermissionServiceTest {

    @Mock
    private MenuAuthRequestRepository requestRepository;

    @Mock
    private UserMenuAuthorizationRepository authorizationRepository;

    @Mock
    private SystemMenuRepository systemMenuRepository;

    @Mock
    private PortalMenuRepository portalMenuRepository;

    @Mock
    private SystemService systemService;

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private MenuPermissionService permissionService;

    @Test
    void duplicatePendingRequestIsRejected() {
        UUID userId = UUID.randomUUID();
        stubActiveRequestTarget(userId);
        when(authorizationRepository.existsByUserIdAndSystemIdAndMenuCodeAndActiveTrue(
                userId,
                "DISASTER",
                "TRAINING_LIST"))
                .thenReturn(false);
        when(requestRepository.existsByUserIdAndSystemIdAndMenuCodeAndStatus(
                userId,
                "DISASTER",
                "TRAINING_LIST",
                MenuAuthRequestStatus.PENDING))
                .thenReturn(true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> permissionService.requestMenu(
                        userId,
                        new CreateMenuAuthRequest(
                                "DISASTER",
                                "TRAINING_LIST",
                                "업무상 필요")));

        assertEquals(ErrorCode.MENU_AUTH_REQUEST_ALREADY_PENDING, exception.errorCode());
        verify(requestRepository, never()).saveAndFlush(any());
    }

    @Test
    void approvalCreatesCurrentAuthorizationAndChangesRequestHistory() {
        UUID userId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        stubActiveRequestTarget(userId);
        MenuAuthRequestEntity request = new MenuAuthRequestEntity(
                userId,
                "DISASTER",
                "TRAINING_LIST",
                "업무상 필요");
        when(requestRepository.findByIdForUpdate(requestId)).thenReturn(Optional.of(request));
        when(authorizationRepository.findForUpdate(userId, "DISASTER", "TRAINING_LIST"))
                .thenReturn(Optional.empty());
        when(authorizationRepository.saveAndFlush(any(UserMenuAuthorizationEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(requestRepository.saveAndFlush(request)).thenReturn(request);

        var result = permissionService.approveRequest(adminId, requestId, "승인");

        assertEquals(MenuAuthRequestStatus.APPROVED, result.status());
        ArgumentCaptor<UserMenuAuthorizationEntity> authorizationCaptor =
                ArgumentCaptor.forClass(UserMenuAuthorizationEntity.class);
        verify(authorizationRepository).saveAndFlush(authorizationCaptor.capture());
        assertEquals(userId, authorizationCaptor.getValue().getUserId());
        assertEquals(adminId, authorizationCaptor.getValue().getGrantedBy());
        assertNull(authorizationCaptor.getValue().getRevokedAt());
    }

    @Test
    void inactiveMenusCannotBeRequested() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(activeUser(userId)));
        when(systemService.getSystemEntity("DISASTER")).thenReturn(activeSystem());
        when(systemMenuRepository.findBySystemIdAndMenuCode("DISASTER", "TRAINING_LIST"))
                .thenReturn(Optional.of(new SystemMenuEntity(
                        "DISASTER",
                        "TRAINING_LIST",
                        null,
                        "훈련 현황",
                        "/embed/training/list",
                        1,
                        "N",
                        1,
                        java.time.Instant.now())));
        when(portalMenuRepository.findBySystemIdAndMenuCode("DISASTER", "TRAINING_LIST"))
                .thenReturn(Optional.of(new PortalMenuEntity("DISASTER", "TRAINING_LIST")));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> permissionService.requestMenu(
                        userId,
                        new CreateMenuAuthRequest("DISASTER", "TRAINING_LIST", null)));

        assertEquals(ErrorCode.MENU_INACTIVE, exception.errorCode());
        verify(requestRepository, never()).saveAndFlush(any());
    }

    @Test
    void batchRequestSavesAllValidatedMenusInOneOperation() {
        UUID userId = UUID.randomUUID();
        stubActiveRequestTarget(userId);
        stubActiveRequestTargetForMenu("WORK_LIST");
        when(authorizationRepository.existsByUserIdAndSystemIdAndMenuCodeAndActiveTrue(
                userId, "DISASTER", "TRAINING_LIST")).thenReturn(false);
        when(requestRepository.existsByUserIdAndSystemIdAndMenuCodeAndStatus(
                userId, "DISASTER", "TRAINING_LIST", MenuAuthRequestStatus.PENDING)).thenReturn(false);
        when(authorizationRepository.existsByUserIdAndSystemIdAndMenuCodeAndActiveTrue(
                userId, "DISASTER", "WORK_LIST")).thenReturn(false);
        when(requestRepository.existsByUserIdAndSystemIdAndMenuCodeAndStatus(
                userId, "DISASTER", "WORK_LIST", MenuAuthRequestStatus.PENDING)).thenReturn(false);
        when(requestRepository.saveAllAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = permissionService.requestMenus(
                userId,
                new CreateBatchMenuAuthRequest(
                        "DISASTER",
                        java.util.List.of("TRAINING_LIST", "WORK_LIST"),
                        "업무상 필요"));

        assertEquals(2, result.requestedCount());
        verify(requestRepository).saveAllAndFlush(any());
    }

    @Test
    void duplicateMenuCodeIsRejectedBeforePersistence() {
        UUID userId = UUID.randomUUID();
                when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(activeUser(userId)));
        ApiException exception = assertThrows(
                ApiException.class,
                () -> permissionService.requestMenus(
                        userId,
                        new CreateBatchMenuAuthRequest(
                                "DISASTER",
                                java.util.List.of("TRAINING_LIST", "TRAINING_LIST"),
                                null)));

        assertEquals(ErrorCode.INVALID_REQUEST, exception.errorCode());
        verify(requestRepository, never()).saveAllAndFlush(any());
    }

    @Test
    void batchRequestValidatesEveryMenuBeforePersistence() {
        UUID userId = UUID.randomUUID();
        stubActiveRequestTarget(userId);
        when(systemMenuRepository.findBySystemIdAndMenuCode("DISASTER", "UNKNOWN"))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> permissionService.requestMenus(
                        userId,
                        new CreateBatchMenuAuthRequest(
                                "DISASTER",
                                java.util.List.of("TRAINING_LIST", "UNKNOWN"),
                                null)));

        assertEquals(ErrorCode.MENU_NOT_FOUND, exception.errorCode());
        verify(requestRepository, never()).saveAllAndFlush(any());
    }

    private void stubActiveRequestTarget(UUID userId) {
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(activeUser(userId)));
        when(systemService.getSystemEntity("DISASTER")).thenReturn(activeSystem());
        when(systemMenuRepository.findBySystemIdAndMenuCode("DISASTER", "TRAINING_LIST"))
                .thenReturn(Optional.of(new SystemMenuEntity(
                        "DISASTER",
                        "TRAINING_LIST",
                        null,
                        "훈련 현황",
                        "/embed/training/list",
                        1,
                        "Y",
                        1,
                        java.time.Instant.now())));
        when(portalMenuRepository.findBySystemIdAndMenuCode("DISASTER", "TRAINING_LIST"))
                .thenReturn(Optional.of(new PortalMenuEntity("DISASTER", "TRAINING_LIST")));
    }

    private void stubActiveRequestTargetForMenu(String menuCode) {
        when(systemMenuRepository.findBySystemIdAndMenuCode("DISASTER", menuCode))
                .thenReturn(Optional.of(new SystemMenuEntity(
                        "DISASTER", menuCode, null, menuCode, "/embed/" + menuCode.toLowerCase(),
                        1, "Y", 1, java.time.Instant.now())));
        when(portalMenuRepository.findBySystemIdAndMenuCode("DISASTER", menuCode))
                .thenReturn(Optional.of(new PortalMenuEntity("DISASTER", menuCode)));
    }

    private UserEntity activeUser(UUID userId) {
        return new UserEntity(
                "employee001",
                "홍길동",
                null,
                PortalRole.USER,
                UserStatus.ACTIVE);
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
