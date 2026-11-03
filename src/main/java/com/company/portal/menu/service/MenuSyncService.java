package com.company.portal.menu.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.MenuSyncRunEntity;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.menu.dto.MenuSyncCounts;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemService;

@Service
public class MenuSyncService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MenuSyncService.class);

    private final SystemService systemService;
    private final MenuMetadataClient metadataClient;
    private final MenuSnapshotValidator snapshotValidator;
    private final MenuSnapshotApplier snapshotApplier;
    private final MenuSyncRunService runService;

    public MenuSyncService(
            SystemService systemService,
            MenuMetadataClient metadataClient,
            MenuSnapshotValidator snapshotValidator,
            MenuSnapshotApplier snapshotApplier,
            MenuSyncRunService runService) {
        this.systemService = systemService;
        this.metadataClient = metadataClient;
        this.snapshotValidator = snapshotValidator;
        this.snapshotApplier = snapshotApplier;
        this.runService = runService;
    }

    public MenuSyncRunView synchronize(String systemId) {
        SystemEntity system = systemService.getSystemEntity(systemId);
        MenuSyncRunEntity run = runService.start(systemId);
        if (!system.isEnabled()) {
            return fail(run.getSyncRunId(), "SYSTEM_DISABLED", "비활성화된 시스템은 동기화할 수 없습니다.");
        }

        try {
            MenuMetadataSnapshot snapshot = metadataClient.fetchSnapshot(system);
            snapshotValidator.validate(systemId, snapshot);
            MenuSyncCounts counts = snapshotApplier.apply(systemId, snapshot);
            return runService.succeed(run.getSyncRunId(), snapshot.menus().size(), counts);
        } catch (ApiException exception) {
            ErrorCode errorCode = exception.errorCode();
            return fail(run.getSyncRunId(), errorCode.name(), errorCode.message());
        } catch (RestClientException exception) {
            LOGGER.warn("Menu metadata request failed for system {} ({})",
                    systemId,
                    exception.getClass().getSimpleName());
            return fail(
                    run.getSyncRunId(),
                    ErrorCode.MENU_SOURCE_UNAVAILABLE.name(),
                    ErrorCode.MENU_SOURCE_UNAVAILABLE.message());
        } catch (DataAccessException exception) {
            LOGGER.error("Menu sync persistence failed for system {} (run {})",
                    systemId,
                    run.getSyncRunId(),
                    exception);
            return fail(
                    run.getSyncRunId(),
                    ErrorCode.MENU_SYNC_STORAGE_FAILED.name(),
                    ErrorCode.MENU_SYNC_STORAGE_FAILED.message());
        }
    }

    private MenuSyncRunView fail(
            java.util.UUID syncRunId,
            String errorCode,
            String errorMessage) {
        return runService.fail(syncRunId, errorCode, errorMessage);
    }
}
