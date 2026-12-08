package com.company.portal.menu.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.dto.MenuView;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;
import com.company.portal.permission.domain.MenuAuthRequestStatus;
import com.company.portal.permission.domain.UserMenuAuthorizationEntity;
import com.company.portal.permission.repository.MenuAuthRequestRepository;
import com.company.portal.permission.repository.UserMenuAuthorizationRepository;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.dto.MySystemView;
import com.company.portal.system.repository.SystemRepository;
import com.company.portal.system.service.SystemService;

@Service
public class MenuQueryService {

    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;
    private final SystemService systemService;
    private final SystemRepository systemRepository;
    private final UserMenuAuthorizationRepository authorizationRepository;
    private final MenuAuthRequestRepository requestRepository;

    public MenuQueryService(
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository,
            SystemService systemService,
            SystemRepository systemRepository,
            UserMenuAuthorizationRepository authorizationRepository,
            MenuAuthRequestRepository requestRepository) {
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
        this.systemService = systemService;
        this.systemRepository = systemRepository;
        this.authorizationRepository = authorizationRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional(readOnly = true)
    public Page<MenuView> findAllMenus(int page, int size) {
        Page<SystemMenuEntity> sources = systemMenuRepository.findAll(
                PageRequest.of(
                        page,
                        size,
                        Sort.by(Sort.Order.asc("systemId"), Sort.Order.asc("menuCode"))));
        List<String> systemIds = sources.getContent().stream()
                .map(SystemMenuEntity::getSystemId)
                .distinct()
                .toList();
        Map<MenuKey, PortalMenuEntity> portalMenus = systemIds.isEmpty()
                ? Map.of()
                : toPortalMap(portalMenuRepository.findAllBySystemIdIn(systemIds));
        return sources.map(source -> MenuView.from(
                source,
                portalMenus.get(new MenuKey(source.getSystemId(), source.getMenuCode()))));
    }

    @Transactional(readOnly = true)
    public Page<MenuView> findSystemMenus(String systemId, int page, int size) {
        systemService.getSystemEntity(systemId);
        Page<SystemMenuEntity> sources = systemMenuRepository.findAllBySystemId(
                systemId,
                PageRequest.of(page, size, Sort.by(Sort.Order.asc("sortOrder"), Sort.Order.asc("menuCode"))));
        Map<MenuKey, PortalMenuEntity> portalMenus = toPortalMap(
                portalMenuRepository.findAllBySystemId(systemId));
        return sources.map(source -> MenuView.from(
                source,
                portalMenus.get(new MenuKey(source.getSystemId(), source.getMenuCode()))));
    }

    @Transactional(readOnly = true)
    public List<MenuView> findUserMenus(UUID userId) {
        List<UserMenuAuthorizationEntity> authorizations =
                authorizationRepository.findAllByUserIdAndActiveTrueOrderBySystemIdAscMenuCodeAsc(userId);
        Map<MenuKey, MenuView> eligibleMenus = loadEligibleMenus(authorizations);
        return authorizations.stream()
                .map(authorization -> eligibleMenus.get(
                        new MenuKey(authorization.getSystemId(), authorization.getMenuCode())))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

        @Transactional(readOnly = true)
        public List<MySystemView> findUserSystems(UUID userId) {
                return findUserMenus(userId).stream()
                                .map(MenuView::systemId)
                                .distinct()
                                .map(systemRepository::findById)
                                .flatMap(java.util.Optional::stream)
                                .map(MySystemView::from)
                                .toList();
        }

    @Transactional(readOnly = true)
    public List<MenuView> findRequestableMenus(UUID userId) {
        List<SystemMenuEntity> activeSources =
                systemMenuRepository.findAllByActiveTrueOrderBySystemIdAscSortOrderAscMenuCodeAsc();
        if (activeSources.isEmpty()) {
            return List.of();
        }

        List<String> systemIds = activeSources.stream()
                .map(SystemMenuEntity::getSystemId)
                .distinct()
                .toList();
        Map<String, SystemEntity> systems = systemRepository.findAllBySystemIdIn(systemIds).stream()
                .collect(Collectors.toMap(SystemEntity::getSystemId, system -> system));
        Map<MenuKey, PortalMenuEntity> portalMenus = toPortalMap(
                portalMenuRepository.findAllBySystemIdIn(systemIds));
        Set<MenuKey> authorized = authorizationRepository
                .findAllByUserIdAndActiveTrue(userId)
                .stream()
                .map(auth -> new MenuKey(auth.getSystemId(), auth.getMenuCode()))
                .collect(Collectors.toSet());
        Set<MenuKey> pending = requestRepository
                .findAllByUserIdAndStatusOrderBySystemIdAscMenuCodeAsc(
                        userId,
                        MenuAuthRequestStatus.PENDING)
                .stream()
                .map(request -> new MenuKey(request.getSystemId(), request.getMenuCode()))
                .collect(Collectors.toSet());

        return activeSources.stream()
                .filter(source -> {
                    MenuKey key = new MenuKey(source.getSystemId(), source.getMenuCode());
                    PortalMenuEntity portal = portalMenus.get(key);
                    SystemEntity system = systems.get(source.getSystemId());
                    return portal != null
                            && portal.isVisible()
                            && system != null
                            && system.isEnabled()
                            && !authorized.contains(key)
                            && !pending.contains(key);
                })
                .map(source -> MenuView.from(
                        source,
                        portalMenus.get(new MenuKey(source.getSystemId(), source.getMenuCode()))))
                .toList();
    }

    private Map<MenuKey, MenuView> loadEligibleMenus(
            List<UserMenuAuthorizationEntity> authorizations) {
        if (authorizations.isEmpty()) {
            return Map.of();
        }
        List<String> systemIds = authorizations.stream()
                .map(UserMenuAuthorizationEntity::getSystemId)
                .distinct()
                .toList();
        List<String> menuCodes = authorizations.stream()
                .map(UserMenuAuthorizationEntity::getMenuCode)
                .distinct()
                .toList();
        Map<String, SystemEntity> systems = systemRepository.findAllBySystemIdIn(systemIds).stream()
                .collect(Collectors.toMap(SystemEntity::getSystemId, system -> system));
        Map<MenuKey, PortalMenuEntity> portalMenus = toPortalMap(
                portalMenuRepository.findAllBySystemIdInAndMenuCodeIn(systemIds, menuCodes));
        Map<MenuKey, SystemMenuEntity> sourceMenus = systemMenuRepository
                .findAllBySystemIdInAndMenuCodeIn(systemIds, menuCodes)
                .stream()
                .collect(Collectors.toMap(
                        menu -> new MenuKey(menu.getSystemId(), menu.getMenuCode()),
                        menu -> menu));

        Map<MenuKey, MenuView> eligible = new HashMap<>();
        for (UserMenuAuthorizationEntity authorization : authorizations) {
            MenuKey key = new MenuKey(authorization.getSystemId(), authorization.getMenuCode());
            SystemMenuEntity source = sourceMenus.get(key);
            PortalMenuEntity portal = portalMenus.get(key);
            SystemEntity system = systems.get(authorization.getSystemId());
            if (source != null
                    && source.isActive()
                    && portal != null
                    && portal.isVisible()
                    && system != null
                    && system.isEnabled()) {
                eligible.put(key, MenuView.from(source, portal));
            }
        }
        return eligible;
    }

    private Map<MenuKey, PortalMenuEntity> toPortalMap(List<PortalMenuEntity> menus) {
        return menus.stream().collect(Collectors.toMap(
                menu -> new MenuKey(menu.getSystemId(), menu.getMenuCode()),
                menu -> menu));
    }

    private record MenuKey(String systemId, String menuCode) {
    }
}
