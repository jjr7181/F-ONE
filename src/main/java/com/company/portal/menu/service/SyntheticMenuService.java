package com.company.portal.menu.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;

/**
 * Manages the single Backend-generated "synthetic" menu that represents direct access
 * to a SSO-not-required system, without relying on that system's (nonexistent) menu
 * API. The synthetic menu plugs into the existing menu-based authorization model
 * unchanged: it is an ordinary, active {@link SystemMenuEntity}/{@link PortalMenuEntity}
 * pair that {@code SystemMenuAccessValidator} and {@code MenuQueryService} see like any
 * other menu, but it is flagged internally so it can be told apart from menus
 * synchronized from a real external menu API and safely replaced once SSO is
 * activated for the system.
 */
@Service
public class SyntheticMenuService {

    /**
     * Stable, unique-per-system menu code for the synthetic menu. Combined with the
     * owning systemId (the natural partitioning key for menu codes), this cannot
     * collide with any menu code an external system's real menu API could supply,
     * because real menu codes are namespaced per system as well and this constant is
     * reserved for Backend-generated entries only.
     */
    public static final String SYNTHETIC_MENU_CODE = "__DIRECT_ACCESS__";

    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;
    private final UserMenuAuthorizationRepository authorizationRepository;

    public SyntheticMenuService(
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository,
            UserMenuAuthorizationRepository authorizationRepository) {
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
        this.authorizationRepository = authorizationRepository;
    }

    /**
     * Creates the synthetic menu for a SSO-not-required system if it does not already
     * exist. Safe to call repeatedly (e.g. on a retried approval) without creating
     * duplicates.
     */
    @Transactional
    public void ensureSyntheticMenu(String systemId, String systemName, String menuUrl) {
        Instant now = Instant.now();
        if (systemMenuRepository.findBySystemIdAndMenuCode(systemId, SYNTHETIC_MENU_CODE).isEmpty()) {
            systemMenuRepository.saveAndFlush(
                    SystemMenuEntity.createSynthetic(systemId, SYNTHETIC_MENU_CODE, systemName, menuUrl, now));
        }
        if (portalMenuRepository.findBySystemIdAndMenuCode(systemId, SYNTHETIC_MENU_CODE).isEmpty()) {
            portalMenuRepository.saveAndFlush(new PortalMenuEntity(systemId, SYNTHETIC_MENU_CODE));
        }
    }

    /**
     * Removes the synthetic menu once a system has been switched to real,
     * API-synchronized menus, and revokes any user authorizations that were granted
     * against the synthetic menu code. Per the design, synthetic-menu authorizations
     * are never silently carried over to the real menu structure: users must
     * re-request access to the newly synchronized real menus.
     */
    @Transactional
    public void replaceSyntheticMenuWithRealSync(String systemId, UUID adminUserId) {
        List<UserMenuAuthorizationEntity> authorizations =
                authorizationRepository.findAllBySystemIdAndMenuCode(systemId, SYNTHETIC_MENU_CODE);
        for (UserMenuAuthorizationEntity authorization : authorizations) {
            if (authorization.isActive()) {
                authorization.revoke(adminUserId);
            }
        }
        systemMenuRepository.findBySystemIdAndMenuCode(systemId, SYNTHETIC_MENU_CODE)
                .ifPresent(systemMenuRepository::delete);
        portalMenuRepository.findBySystemIdAndMenuCode(systemId, SYNTHETIC_MENU_CODE)
                .ifPresent(portalMenuRepository::delete);
    }

    public boolean isSyntheticMenuCode(String menuCode) {
        return SYNTHETIC_MENU_CODE.equals(menuCode);
    }
}
