package com.company.portal.menu.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.company.portal.menu.domain.MenuSyncStatus;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.system.service.SystemService;

@Component
public class MenuSyncScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MenuSyncScheduler.class);

    private final SystemService systemService;
    private final MenuSyncService menuSyncService;

    public MenuSyncScheduler(SystemService systemService, MenuSyncService menuSyncService) {
        this.systemService = systemService;
        this.menuSyncService = menuSyncService;
    }

    @Scheduled(
            initialDelayString = "${portal.menu-sync.initial-delay-ms:60000}",
            fixedDelayString = "${portal.menu-sync.fixed-delay-ms:3600000}")
    public void synchronizeEnabledSystems() {
        for (String systemId : systemService.findEnabledSystemIds()) {
            MenuSyncRunView result = menuSyncService.synchronize(systemId);
            if (result.status() == MenuSyncStatus.FAILED) {
                LOGGER.warn(
                        "Scheduled menu sync failed for system {} (run {}, code {})",
                        systemId,
                        result.syncRunId(),
                        result.errorCode());
            }
        }
    }
}
