package com.company.portal.permission.service;

import java.util.List;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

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
import com.company.portal.permission.dto.MenuAuthRequestView;
import com.company.portal.permission.dto.UserMenuAuthorizationView;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemService;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;
import com.company.portal.user.service.UserService;

@Service
public class MenuPermissionService {

    private final MenuAuthRequestRepository requestRepository;
    private final UserMenuAuthorizationRepository authorizationRepository;
    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;
    private final SystemService systemService;
    private final UserService userService;
    private final UserRepository userRepository;

    public MenuPermissionService(
            MenuAuthRequestRepository requestRepository,
            UserMenuAuthorizationRepository authorizationRepository,
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository,
            SystemService systemService,
            UserService userService,
            UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.authorizationRepository = authorizationRepository;
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
        this.systemService = systemService;
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @Transactional
    public MenuAuthRequestView requestMenu(UUID userId, CreateMenuAuthRequest request) {
        ensureActiveUser(userId);
        ensureRequestableMenu(request.systemId(), request.menuCode());
        if (authorizationRepository.existsByUserIdAndSystemIdAndMenuCodeAndActiveTrue(
                userId,
                request.systemId(),
                request.menuCode())) {
            throw new ApiException(ErrorCode.MENU_AUTHORIZATION_ALREADY_ACTIVE);
        }
        if (requestRepository.existsByUserIdAndSystemIdAndMenuCodeAndStatus(
                userId,
                request.systemId(),
                request.menuCode(),
                MenuAuthRequestStatus.PENDING)) {
            throw new ApiException(ErrorCode.MENU_AUTH_REQUEST_ALREADY_PENDING);
        }

        try {
            MenuAuthRequestEntity entity = requestRepository.saveAndFlush(new MenuAuthRequestEntity(
                    userId,
                    request.systemId(),
                    request.menuCode(),
                    request.requestMessage()));
            return MenuAuthRequestView.from(entity);
        } catch (DataIntegrityViolationException exception) {
            if (hasConstraint(exception, "UK_TB_MENU_AUTH_REQUEST_PENDING")) {
                throw new ApiException(ErrorCode.MENU_AUTH_REQUEST_ALREADY_PENDING);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public Page<MenuAuthRequestView> findMyRequests(UUID userId, int page, int size) {
        return requestRepository.findAllByUserIdOrderByRequestedAtDesc(
                        userId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "requestedAt")))
                .map(MenuAuthRequestView::from);
    }

    @Transactional
    public MenuAuthRequestView cancelRequest(UUID userId, UUID requestId) {
        MenuAuthRequestEntity request = getRequestForUpdate(requestId);
        if (!request.getUserId().equals(userId)) {
            throw new ApiException(ErrorCode.MENU_AUTH_REQUEST_NOT_FOUND);
        }
        requirePending(request);
        request.cancel();
        return MenuAuthRequestView.from(requestRepository.saveAndFlush(request));
    }

    @Transactional(readOnly = true)
    public Page<MenuAuthRequestView> findAdminRequests(
            MenuAuthRequestStatus status,
            int page,
            int size) {
        return requestRepository.findAllByStatusOrderByRequestedAtAsc(
                        status,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "requestedAt")))
                .map(MenuAuthRequestView::from);
    }

    @Transactional
    public MenuAuthRequestView approveRequest(
            UUID adminUserId,
            UUID requestId,
            String reason) {
        MenuAuthRequestEntity request = getRequestForUpdate(requestId);
        requirePending(request);
        ensureActiveUser(request.getUserId());
        ensureRequestableMenu(request.getSystemId(), request.getMenuCode());

        UserMenuAuthorizationEntity authorization = authorizationRepository.findForUpdate(
                        request.getUserId(),
                        request.getSystemId(),
                        request.getMenuCode())
                .orElse(null);
        if (authorization != null && authorization.isActive()) {
            throw new ApiException(ErrorCode.MENU_AUTHORIZATION_ALREADY_ACTIVE);
        }
        if (authorization == null) {
            authorization = new UserMenuAuthorizationEntity(
                    request.getUserId(),
                    request.getSystemId(),
                    request.getMenuCode(),
                    adminUserId);
        } else {
            authorization.grant(adminUserId);
        }

        authorizationRepository.saveAndFlush(authorization);
        request.approve(adminUserId, reason);
        return MenuAuthRequestView.from(requestRepository.saveAndFlush(request));
    }

    @Transactional
    public MenuAuthRequestView rejectRequest(
            UUID adminUserId,
            UUID requestId,
            String reason) {
        requireReason(reason);
        MenuAuthRequestEntity request = getRequestForUpdate(requestId);
        requirePending(request);
        request.reject(adminUserId, reason);
        return MenuAuthRequestView.from(requestRepository.saveAndFlush(request));
    }

    @Transactional(readOnly = true)
    public List<UserMenuAuthorizationView> findUserAuthorizations(UUID userId) {
        userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        return authorizationRepository.findAllByUserIdOrderBySystemIdAscMenuCodeAsc(userId)
                .stream()
                .map(UserMenuAuthorizationView::from)
                .toList();
    }

    @Transactional
    public UserMenuAuthorizationView revokeAuthorization(
            UUID adminUserId,
            UUID userId,
            String systemId,
            String menuCode,
            String reason) {
        requireReason(reason);
        userService.getUserEntity(userId);
        UserMenuAuthorizationEntity authorization = authorizationRepository.findForUpdate(
                        userId,
                        systemId,
                        menuCode)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_AUTHORIZATION_NOT_ACTIVE));
        if (!authorization.isActive()) {
            throw new ApiException(ErrorCode.MENU_AUTHORIZATION_NOT_ACTIVE);
        }

        MenuAuthRequestEntity approvedRequest = requestRepository
                .findFirstByUserIdAndSystemIdAndMenuCodeAndStatusOrderByProcessedAtDesc(
                        userId,
                        systemId,
                        menuCode,
                        MenuAuthRequestStatus.APPROVED)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_AUTH_HISTORY_NOT_FOUND));

        authorization.revoke(adminUserId);
        approvedRequest.revoke(adminUserId, reason);
        authorizationRepository.saveAndFlush(authorization);
        requestRepository.saveAndFlush(approvedRequest);
        return UserMenuAuthorizationView.from(authorization);
    }

    private void ensureActiveUser(UUID userId) {
        UserEntity user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.USER_INACTIVE);
        }
    }

    private void ensureRequestableMenu(String systemId, String menuCode) {
        SystemEntity system = systemService.getSystemEntity(systemId);
        if (!system.isEnabled()) {
            throw new ApiException(ErrorCode.SYSTEM_DISABLED);
        }
        SystemMenuEntity menu = systemMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_NOT_FOUND));
        PortalMenuEntity portalMenu = portalMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElse(null);
        if (!menu.isActive() || portalMenu == null || !portalMenu.isVisible()) {
            throw new ApiException(ErrorCode.MENU_INACTIVE);
        }
    }

    private MenuAuthRequestEntity getRequestForUpdate(UUID requestId) {
        return requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_AUTH_REQUEST_NOT_FOUND));
    }

    private void requirePending(MenuAuthRequestEntity request) {
        if (request.getStatus() != MenuAuthRequestStatus.PENDING) {
            throw new ApiException(ErrorCode.MENU_AUTH_REQUEST_NOT_PENDING);
        }
    }

    private void requireReason(String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    private boolean hasConstraint(Throwable exception, String constraintName) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && constraintName.equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
