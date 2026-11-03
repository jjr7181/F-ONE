package com.company.portal.menu.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.menu.domain.PortalMenuEntity;
import com.company.portal.menu.domain.SystemMenuEntity;
import com.company.portal.menu.dto.MenuMetadataItem;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.menu.dto.MenuSyncCounts;
import com.company.portal.menu.repository.PortalMenuRepository;
import com.company.portal.menu.repository.SystemMenuRepository;

@Service
public class MenuSnapshotApplier {

    private final SystemMenuRepository systemMenuRepository;
    private final PortalMenuRepository portalMenuRepository;

    public MenuSnapshotApplier(
            SystemMenuRepository systemMenuRepository,
            PortalMenuRepository portalMenuRepository) {
        this.systemMenuRepository = systemMenuRepository;
        this.portalMenuRepository = portalMenuRepository;
    }

    @Transactional
    public MenuSyncCounts apply(String systemId, MenuMetadataSnapshot snapshot) {
        Instant syncedAt = Instant.now();
        Map<String, SystemMenuEntity> existingMenus = new HashMap<>();
        for (SystemMenuEntity menu : systemMenuRepository.findAllBySystemId(systemId)) {
            existingMenus.put(menu.getMenuCode(), menu);
        }

        Set<String> existingPortalCodes = new HashSet<>();
        for (PortalMenuEntity menu : portalMenuRepository.findAllBySystemId(systemId)) {
            existingPortalCodes.add(menu.getMenuCode());
        }

        List<SystemMenuEntity> sourceChanges = new ArrayList<>();
        List<PortalMenuEntity> newPortalMenus = new ArrayList<>();
        Set<String> snapshotCodes = new HashSet<>();
        int added = 0;
        int updated = 0;

        for (MenuMetadataItem item : snapshot.menus()) {
            snapshotCodes.add(item.menuCode());
            SystemMenuEntity menu = existingMenus.get(item.menuCode());
            if (menu == null) {
                menu = new SystemMenuEntity(
                        systemId,
                        item.menuCode(),
                        item.parentCode(),
                        item.menuName(),
                        item.menuUrl(),
                        item.sortOrder(),
                        item.useYn(),
                        snapshot.version(),
                        syncedAt);
                added++;
            } else if (menu.applySnapshot(
                    item.parentCode(),
                    item.menuName(),
                    item.menuUrl(),
                    item.sortOrder(),
                    item.useYn(),
                    snapshot.version(),
                    syncedAt)) {
                updated++;
            }
            sourceChanges.add(menu);

            if (existingPortalCodes.add(item.menuCode())) {
                newPortalMenus.add(new PortalMenuEntity(systemId, item.menuCode()));
            }
        }

        int deactivated = 0;
        for (SystemMenuEntity menu : existingMenus.values()) {
            if (!snapshotCodes.contains(menu.getMenuCode()) && menu.deactivate(syncedAt)) {
                deactivated++;
                sourceChanges.add(menu);
            }
        }

        systemMenuRepository.saveAllAndFlush(sourceChanges);
        portalMenuRepository.saveAllAndFlush(newPortalMenus);
        return new MenuSyncCounts(added, updated, deactivated);
    }
}
