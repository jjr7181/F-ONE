package com.company.portal.sso.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemService;
import com.company.portal.user.domain.UserEntity;
import com.company.portal.user.domain.UserStatus;
import com.company.portal.user.repository.UserRepository;

/**
 * Single source of truth for the authorization checks that must pass before a user is
 * allowed to reach an external system's menu, regardless of whether that access happens
 * through SSO handoff or through the non-SSO direct access API. Keeping
 * this logic in one place guarantees that enabling "SSO 미사용" for a system never lowers
 * the bar for the authorization checks that are otherwise enforced by SSO handoff.
 */
@Component
public class SystemMenuAccessValidator {

    private final UserRepository userRepository;
    private final SystemService systemService;
    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;
    private final UserMenuAuthorizationRepository authorizationRepository;

    public SystemMenuAccessValidator(
            UserRepository userRepository,
            SystemService systemService,
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository,
            UserMenuAuthorizationRepository authorizationRepository) {
        this.userRepository = userRepository;
        this.systemService = systemService;
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
        this.authorizationRepository = authorizationRepository;
    }

    /**
     * Validates that {@code userId} may access {@code menuCode} within {@code systemId}
     * right now, acquiring row locks on the user and authorization records so the result
     * is accurate even under concurrent modification (e.g. a permission revocation).
     */
    public MenuAccessContext validate(UUID userId, String systemId, String menuCode) {
        UserEntity user = getActiveUserForUpdate(userId);
        SystemEntity system = getEnabledSystem(systemId);
        SystemMenuEntity systemMenu = systemMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_NOT_FOUND));
        PortalMenuEntity portalMenu = requireVisibleMenu(systemMenu, systemId, menuCode);
        requireActiveAuthorization(userId, systemId, menuCode);
        return new MenuAccessContext(user, system, systemMenu, portalMenu);
    }

    public UserEntity getActiveUserForUpdate(UUID userId) {
        UserEntity user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_NOT_FOUND));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(ErrorCode.USER_INACTIVE);
        }
        return user;
    }

    public SystemEntity getEnabledSystem(String systemId) {
        SystemEntity system = systemService.getSystemEntity(systemId);
        if (!system.isEnabled()) {
            throw new ApiException(ErrorCode.SYSTEM_DISABLED);
        }
        return system;
    }

    /** Returns {@code systemId}'s {@link SystemMenuEntity} for {@code menuCode} if it is active and
     * visible in the portal menu tree; used directly by SSO handoff and menu-access checks. */
    public SystemMenuEntity getVisibleMenu(String systemId, String menuCode) {
        SystemMenuEntity menu = systemMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_NOT_FOUND));
        requireVisibleMenu(menu, systemId, menuCode);
        return menu;
    }

    private PortalMenuEntity requireVisibleMenu(SystemMenuEntity menu, String systemId, String menuCode) {
        PortalMenuEntity portalMenu = portalMenuRepository.findBySystemIdAndMenuCode(systemId, menuCode)
                .orElse(null);
        if (!menu.isActive() || portalMenu == null || !portalMenu.isVisible()) {
            throw new ApiException(ErrorCode.MENU_INACTIVE);
        }
        return portalMenu;
    }

    public void requireActiveAuthorization(UUID userId, String systemId, String menuCode) {
        UserMenuAuthorizationEntity authorization = authorizationRepository
                .findForUpdate(userId, systemId, menuCode)
                .orElse(null);
        if (authorization == null || !authorization.isActive()) {
            throw new ApiException(ErrorCode.MENU_AUTHORIZATION_REQUIRED);
        }
    }

    /** Snapshot of the entities validated during a {@link #validate} call. */
    public record MenuAccessContext(
            UserEntity user,
            SystemEntity system,
            SystemMenuEntity systemMenu,
            PortalMenuEntity portalMenu) {
    }
}
