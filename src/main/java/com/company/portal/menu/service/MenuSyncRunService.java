package com.company.portal.menu.service;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.domain.MenuSyncRunEntity;
import com.company.portal.menu.dto.MenuSyncCounts;
import com.company.portal.menu.dto.MenuSyncRunView;
import com.company.portal.menu.repository.MenuSyncRunRepository;
import com.company.portal.system.service.SystemService;

@Service
public class MenuSyncRunService {

    private final MenuSyncRunRepository runRepository;
    private final SystemService systemService;

    public MenuSyncRunService(
            MenuSyncRunRepository runRepository,
            SystemService systemService) {
        this.runRepository = runRepository;
        this.systemService = systemService;
    }

    @Transactional
    public MenuSyncRunEntity start(String systemId) {
        return runRepository.saveAndFlush(new MenuSyncRunEntity(systemId));
    }

    @Transactional
    public MenuSyncRunView succeed(
            UUID syncRunId,
            int menuCount,
            MenuSyncCounts counts) {
        MenuSyncRunEntity run = getRun(syncRunId);
        run.succeed(menuCount, counts.added(), counts.updated(), counts.deactivated());
        return MenuSyncRunView.from(runRepository.saveAndFlush(run));
    }

    @Transactional
    public MenuSyncRunView fail(UUID syncRunId, String errorCode, String errorMessage) {
        MenuSyncRunEntity run = getRun(syncRunId);
        run.fail(errorCode, errorMessage);
        return MenuSyncRunView.from(runRepository.saveAndFlush(run));
    }

    @Transactional(readOnly = true)
    public List<MenuSyncRunView> findRuns(String systemId, int limit) {
        systemService.getSystemEntity(systemId);
        return runRepository.findAllBySystemIdOrderByStartedAtDesc(
                        systemId,
                        PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "startedAt")))
                .stream()
                .map(MenuSyncRunView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MenuSyncRunView findRun(String systemId, UUID syncRunId) {
        systemService.getSystemEntity(systemId);
        return runRepository.findBySystemIdAndSyncRunId(systemId, syncRunId)
                .map(MenuSyncRunView::from)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_SYNC_RUN_NOT_FOUND));
    }

    private MenuSyncRunEntity getRun(UUID syncRunId) {
        return runRepository.findById(syncRunId)
                .orElseThrow(() -> new ApiException(ErrorCode.MENU_SYNC_RUN_NOT_FOUND));
    }
}
